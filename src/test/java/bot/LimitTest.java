package bot;

import bot.gateway.TelegramGateway;
import bot.input.Input;
import bot.model.Expense;
import bot.model.ExpenseCategory;
import bot.storage.FileStorage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class LimitTest implements TelegramGateway {
    @TempDir
    Path directory;
    private FileStorage storage;
    private Consumer<Input> handler;
    private String answer;

    @BeforeEach
    void startBot() throws IOException {
        storage = new FileStorage(directory);
        new Bot(this, storage).start();
    }

    private String send(long chatId, String text) {
        handler.accept(Input.fromText(chatId, text));
        return answer;
    }

    @Test
    void remainingBudget() throws IOException {
        assertTrue(send(1, "/limit 100.50 еда").contains("100.50 ₽"));
        assertTrue(send(1, "40 еда").contains("Осталось на месяц: 60.50 ₽"));
        assertTrue(send(1, "60.50 еда").contains("Осталось на месяц: 0.00 ₽"));
        assertTrue(send(1, "0.01 еда").contains("Лимит превышен на 0.01 ₽"));
        assertEquals(3, storage.loadExpenses(1).size());
    }

    @Test
    void separateMonths() throws IOException {
        LocalDateTime date = LocalDateTime.now().withDayOfMonth(1).toLocalDate().atStartOfDay();
        storage.saveExpenses(1, List.of(
                new Expense(1, 20000, ExpenseCategory.FOOD, "", date.minusSeconds(1)),
                new Expense(2, 3000, ExpenseCategory.FOOD, "", date)
        ));
        send(1, "/limit 100 еда");
        startBot();
        assertTrue(send(1, "20 еда").contains("Осталось на месяц: 50.00 ₽"));
        assertEquals(3, storage.loadExpenses(1).size());
    }

    @Test
    void separateChatsAndCategories() {
        send(1, "/limit 100 еда");
        send(1, "/limit 50 транспорт");
        assertFalse(send(2, "200 еда").contains("Лимит"));
        assertTrue(send(1, "40 транспорт").contains("Осталось на месяц: 10.00 ₽"));
        assertTrue(send(1, "20 еда").contains("Осталось на месяц: 80.00 ₽"));
        send(1, "/limit 200 еда");
        assertTrue(send(1, "30 еда").contains("Осталось на месяц: 150.00 ₽"));
    }

    @Test
    void invalidLimit() throws IOException {
        send(1, "/limit 100 еда");
        for (String text : List.of("/limit", "/limit -1 еда", "/limit 0 еда", "/limit 1.001 еда",
                "/limit 20 кофе", "/limit 20 еда обед")) {
            assertFalse(send(1, text).contains("Лимит на месяц"));
        }
        assertEquals(10000, storage.loadLimit(1, ExpenseCategory.FOOD));
        assertTrue(storage.loadExpenses(1).isEmpty());
    }

    @Override
    public void start(Consumer<Input> handler) {
        this.handler = handler;
    }

    @Override
    public void sendMessage(long chatId, String text) {
        answer = text;
    }
}
