package bot;

import bot.gateway.TelegramGateway;
import bot.input.Input;
import bot.model.Expense;
import bot.model.ExpenseCategory;
import bot.storage.ExpenseStorage;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class StatsTest implements TelegramGateway, ExpenseStorage {
    private Consumer<Input> handler;
    private String answer;
    private List<Expense> expenses = List.of();

    private String stats(String text) {
        new Bot(this, this).start();
        handler.accept(Input.fromText(1, text));
        return answer;
    }

    @Test
    void customPeriod() {
        expenses = List.of(
                new Expense(1, 50000, ExpenseCategory.OTHER, "", LocalDateTime.parse("2024-02-27T23:59")),
                new Expense(2, 1050, ExpenseCategory.FOOD, "", LocalDateTime.parse("2024-02-28T00:00")),
                new Expense(3, 1500, ExpenseCategory.TRANSPORT, "такси", LocalDateTime.parse("2024-02-29T12:00")),
                new Expense(4, 1001, ExpenseCategory.FOOD, "", LocalDateTime.parse("2024-02-29T23:59:59")),
                new Expense(5, 60000, ExpenseCategory.OTHER, "", LocalDateTime.parse("2024-03-01T00:00"))
        );

        assertEquals("""
Расходы за 28.02.2024 — 29.02.2024
Всего: 35.51 ₽
🍔 еда — 20.51 ₽
🚌 транспорт — 15.00 ₽
Самая крупная трата: #3 транспорт — 15.00 ₽ (29.02.2024)
такси""", stats("/stats 28.02.2024 29.02.2024"));
        assertTrue(stats("/stats 29.02.2024 29.02.2024").contains("Всего: 25.01 ₽"));
    }

    @Test
    void currentWeek() {
        checkPeriod("/stats week", LocalDate.now().with(DayOfWeek.MONDAY));
    }

    @Test
    void currentMonth() {
        checkPeriod("/stats month", LocalDate.now().withDayOfMonth(1));
    }

    private void checkPeriod(String command, LocalDate start) {
        expenses = List.of(
                new Expense(1, 500, ExpenseCategory.FOOD, "", start.minusDays(1).atStartOfDay()),
                new Expense(2, 100, ExpenseCategory.FOOD, "", start.atStartOfDay()),
                new Expense(3, 200, ExpenseCategory.FOOD, "", LocalDate.now().atStartOfDay()),
                new Expense(4, 900, ExpenseCategory.FOOD, "", LocalDate.now().plusDays(1).atStartOfDay())
        );
        assertTrue(stats(command).contains("Всего: 3.00 ₽"));
    }

    @Test
    void emptyReport() {
        assertEquals("За этот период расходов нет", stats("/stats week"));
    }

    @Test
    void invalidPeriod() {
        assertTrue(stats("/stats").contains("/stats week"));
        assertTrue(stats("/stats 29.02.2025 01.03.2025").contains("Некорректная дата"));
        assertTrue(stats("/stats 02.03.2025 01.03.2025").contains("Дата начала"));
    }

    @Override
    public void start(Consumer<Input> handler) {
        this.handler = handler;
    }

    @Override
    public void sendMessage(long chatId, String text) {
        assertEquals(1, chatId);
        answer = text;
    }

    @Override
    public List<Expense> loadExpenses(long chatId) {
        assertEquals(1, chatId);
        return expenses;
    }

    @Override
    public void saveExpenses(long chatId, List<Expense> expenses) {
        fail();
    }

    @Override
    public List<ExpenseCategory> loadCategories(long chatId) {
        return fail();
    }

    @Override
    public void saveCategories(long chatId, List<ExpenseCategory> categories) {
        fail();
    }

    @Override
    public long loadLimit(long chatId, ExpenseCategory category) {
        return fail();
    }

    @Override
    public void saveLimit(long chatId, ExpenseCategory category, long amount) {
        fail();
    }
}
