package bot;

import bot.gateway.TelegramGateway;
import bot.input.*;
import bot.model.Expense;
import bot.model.ExpenseCategory;
import bot.service.ExpenseService;
import bot.storage.ExpenseStorage;

import java.io.IOException;

import java.util.List;

public class Bot {
    private static final String HELP_TEXT = """
Привет!
Это справка для того, чтобы ты разобрался, что умеет бот.
1./start - начало работы бота
2./categories - напишет какие категории доступны для ввода
3./history - покажет 10 последних твоих вводов трат и категорий
Для того, чтобы ты не ошибся, держи корректный ввод сообщения, чтобы бот добавил его в список: 
Потраченная сумма, категория, комментарий(не обязателен). 
Пример: 250 транспорт такси """;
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
                ParsedExpense parsed = parser.parse(text);
                Expense expense = service.addExpense(chatId, parsed.amount(), parsed.category(), parsed.description());

                answer = "✅ Расход #%d добавлен!\n%s %s — %s\n%s".formatted(
                        expense.id(),
                        expense.category().getEmoji(),
                        expense.category().getTitle(),
                        expense.getFormattedAmount(),
                        expense.description()
                );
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
            case "/categories" -> commandCategories();
            case "/history" -> commandHistory(chatId);
            default -> "Ты написал: " + text;
        };
    }
    private String commandStart() {
        return "Привет! Этот бот поможет тебе учитывать свои расходы\nВведи /help чтобы увидеть список доступных комманд";
    }

    private String commandCategories() {
        StringBuilder result = new StringBuilder();

        for (ExpenseCategory category : ExpenseCategory.values()) {
            result.append(category.getEmoji())
                    .append(" ")
                    .append(category.getTitle())
                    .append("\n");
        }

        return result.toString();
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

    private String commandHelp() {
        return HELP_TEXT;
    }
}
