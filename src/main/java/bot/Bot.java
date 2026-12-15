package bot;

import bot.gateway.TelegramGateway;
import bot.input.*;
import bot.model.Expense;
import bot.model.ExpenseCategory;
import bot.model.ExpenseReport;
import bot.service.ExpenseService;
import bot.storage.ExpenseStorage;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

public class Bot {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final String STATS_HELP = """
/stats week - с понедельника по сегодня
/stats month - с начала месяца по сегодня
/stats 01.03.2026 15.03.2026 - за период включительно""";
    private static final String CATEGORY_HELP = """
/category add кофе - создать категорию
/category rename кофе кафе - переименовать категорию
/category delete кафе - удалить категорию
Название категории пишется одним словом.""";
    private static final String HELP_TEXT = """
Привет!
Это справка для того, чтобы ты разобрался, что умеет бот.
1./start - начало работы бота
2./categories - напишет какие категории доступны для ввода
3./history - покажет 10 последних твоих вводов трат и категорий
4./stats - отчёт о расходах
%s
5./limit 15000 еда - установить или изменить месячный лимит на еду
6./category - свои категории
%s
Для того, чтобы ты не ошибся, держи корректный ввод сообщения, чтобы бот добавил его в список: 
Потраченная сумма, категория, комментарий(не обязателен). 
Пример: 250 транспорт такси """.formatted(STATS_HELP, CATEGORY_HELP);
    private final TelegramGateway gateway;
    private final ExpenseParser parser;
    private final ExpenseService service;

    public Bot(TelegramGateway gateway, ExpenseStorage storage) {
        this.gateway = gateway;
        parser = new ExpenseParser();
        service = new ExpenseService(storage);
    }

    public void start() {
        gateway.start(this::processInput);
    }

    private void processInput(Input input) {
        long chatId = input.chatId();
        String text = input.text();

        String answer = "";
        if (input instanceof CommandInput command_input) {
            answer = processCommand(command_input);
        }
        else if (input instanceof ExpenseInput) {
            try {
                ParsedExpense parsed = parser.parse(text, service.getCategories(chatId));
                Expense expense = service.addExpense(chatId, parsed.amount(), parsed.category(), parsed.description());

                answer = "✅ Расход #%d добавлен!\n%s %s — %s\n%s".formatted(
                        expense.id(),
                        expense.category().getEmoji(),
                        expense.category().getTitle(),
                        expense.getFormattedAmount(),
                        expense.description()
                );
                answer += budgetMessage(chatId, expense);
            } catch (IllegalArgumentException e) {
                answer = "Ошибка: " + e.getMessage();
            } catch (IOException e) {
                answer = "Не удалось сохранить расход. Попробуйте позже.";
                e.printStackTrace();
            }
        }
        else {
            return;
        }

        gateway.sendMessage(chatId, answer);
    }

    private String processCommand(CommandInput input) {
        long chatId = input.chatId();
        String text = input.text();
        String command = input.command();

        return switch (command) {
            case "/start" -> commandStart();
            case "/help" -> commandHelp();
            case "/categories", "/category" -> commandCategories(chatId, text);
            case "/history" -> commandHistory(chatId);
            case "/stats" -> commandStats(chatId, text);
            case "/limit" -> commandLimit(chatId, text);
            default -> "Ты написал: " + text;
        };
    }
    private String commandStart() {
        return "Привет! Этот бот поможет тебе учитывать свои расходы\nВведи /help чтобы увидеть список доступных комманд";
    }

    private String commandCategories(long chatId, String text) {
        String[] parts = text.trim().split("\\s+");

        try {
            if (parts[0].equals("/categories")) {
                StringBuilder result = new StringBuilder();
                for (ExpenseCategory category : service.getCategories(chatId)) {
                    result.append(category.getEmoji())
                            .append(" ")
                            .append(category.getTitle())
                            .append("\n");
                }
                return result.toString();
            }
            if (parts.length == 3 && parts[1].equals("add")) {
                service.addCategory(chatId, parts[2]);
                return "Категория добавлена: " + parts[2];
            }
            if (parts.length == 4 && parts[1].equals("rename")) {
                service.renameCategory(chatId, parts[2], parts[3]);
                return "Категория переименована: " + parts[2] + " → " + parts[3];
            }
            if (parts.length == 3 && parts[1].equals("delete")) {
                service.deleteCategory(chatId, parts[2]);
                return "Категория удалена: " + parts[2];
            }
            return CATEGORY_HELP;
        } catch (IllegalArgumentException e) {
            return "Ошибка: " + e.getMessage();
        } catch (IOException e) {
            e.printStackTrace();
            return "Не удалось загрузить или сохранить категории";
        }
    }

    private String commandHistory(long chatId) {

        try {
            List<Expense> expenses = service.getExpenses(chatId);
            if (expenses.isEmpty()) return "История расходов пуста";

            StringBuilder sb = new StringBuilder();
            for (int i = expenses.size() - 1;i >= 0 && i >= expenses.size() - 10;i--) {
                Expense expense = expenses.get(i);
                sb.append("#%d %s %s — %s\n".formatted(
                        expense.id(), expense.category().getEmoji(), expense.category().getTitle(), expense.getFormattedAmount()));
                if (!expense.description().isBlank()) sb.append(expense.description()).append("\n");
            }
            return sb.toString();
        } catch (IOException ex) {
            ex.printStackTrace();
            return "Не удалось загрузить историю";
        }
    }

    private String commandLimit(long chatId, String text) {
        String[] parts = text.trim().split("\\s+", 2);
        if (parts.length < 2) return "Пример: /limit 15000 еда";

        try {
            ParsedExpense parsed = parser.parse(parts[1], service.getCategories(chatId));
            if (!parsed.description().isBlank()) return "Пример: /limit 15000 еда";

            service.setLimit(chatId, parsed.category(), parsed.amount());
            return "Лимит на месяц: %s — %s".formatted(
                    parsed.category().getTitle(), Expense.formatAmount(parsed.amount()));
        } catch (IllegalArgumentException e) {
            return "Ошибка: " + e.getMessage();
        } catch (IOException e) {
            e.printStackTrace();
            return "Не удалось сохранить лимит";
        }
    }

    private String budgetMessage(long chatId, Expense expense) {
        try {
            Long remaining = service.getRemainingBudget(chatId, expense);
            if (remaining == null) return "";
            if (remaining < 0) return "\n⚠️ Лимит превышен на " + Expense.formatAmount(-remaining);
            return "\nОсталось на месяц: " + Expense.formatAmount(remaining);
        } catch (IOException | ArithmeticException e) {
            e.printStackTrace();
            return "\nНе удалось проверить лимит";
        }
    }

    private String commandStats(long chatId, String text) {
        String[] parts = text.trim().split("\\s+");
        LocalDate end = LocalDate.now();
        LocalDate start;

        try {
            if (parts.length == 2 && parts[1].equals("week")) {
                start = end.with(DayOfWeek.MONDAY);
            }
            else if (parts.length == 2 && parts[1].equals("month")) {
                start = end.withDayOfMonth(1);
            }
            else if (parts.length == 3) {
                start = LocalDate.parse(parts[1], DATE_FORMAT);
                end = LocalDate.parse(parts[2], DATE_FORMAT);
                if (start.isAfter(end)) return "Дата начала не может быть позже даты окончания";
            }
            else {
                return STATS_HELP;
            }
        } catch (DateTimeParseException e) {
            return "Некорректная дата. Используй формат ДД.ММ.ГГГГ";
        }

        try {
            ExpenseReport report = service.getReport(chatId, start, end);
            Expense largest = report.largest();
            if (largest == null) return "За этот период расходов нет";

            StringBuilder sb = new StringBuilder();
            sb.append("Расходы за %s — %s\n".formatted(start.format(DATE_FORMAT), end.format(DATE_FORMAT)));
            sb.append("Всего: ").append(Expense.formatAmount(report.total_amount())).append("\n");
            report.categories().forEach((category, amount) ->
                    sb.append("%s %s — %s\n".formatted(category.getEmoji(), category.getTitle(), Expense.formatAmount(amount))));

            sb.append("Самая крупная трата: #%d %s — %s (%s)".formatted(
                    largest.id(), largest.category().getTitle(), largest.getFormattedAmount(),
                    largest.dateTime().format(DATE_FORMAT)));
            if (!largest.description().isBlank()) sb.append("\n").append(largest.description());
            return sb.toString();
        } catch (IOException ex) {
            ex.printStackTrace();
            return "Не удалось загрузить расходы";
        } catch (ArithmeticException ex) {
            return "Слишком большая сумма расходов за этот период";
        }
    }

    private String commandHelp() {
        return HELP_TEXT;
    }
}
