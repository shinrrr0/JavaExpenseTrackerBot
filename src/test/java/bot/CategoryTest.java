package bot;

import bot.gateway.TelegramGateway;
import bot.input.Input;
import bot.storage.FileStorage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class CategoryTest implements TelegramGateway {
    @TempDir
    Path directory;
    private Consumer<Input> handler;
    private String answer;

    @BeforeEach
    void startBot() throws IOException {
        new Bot(this, new FileStorage(directory)).start();
    }

    private String send(long chatId, String text) {
        handler.accept(Input.fromText(chatId, text));
        return answer;
    }

    @Test
    void renameCategory() throws IOException {
        send(1, "/category add кофе");
        assertTrue(send(1, "/categories").contains("кофе"));
        send(1, "/limit 500 кофе");
        send(1, "100 Кофе латте");
        send(1, "/category rename кофе кафе");
        startBot();

        assertFalse(send(1, "/categories").contains("кофе"));
        assertTrue(send(1, "20 кофе").contains("Неизвестная категория"));
        assertTrue(send(1, "/history").contains("кафе — 100.00 ₽"));
        assertTrue(send(1, "150 кафе").contains("Осталось на месяц: 250.00 ₽"));
        assertTrue(send(1, "/stats month").contains("кафе — 250.00 ₽"));
    }

    @Test
    void deleteCategory() throws IOException {
        send(1, "/category add кофе");
        send(1, "/limit 100 кофе");
        send(1, "80 кофе");
        send(1, "/category delete КОФЕ");
        startBot();

        assertFalse(send(1, "/categories").contains("кофе"));
        assertTrue(send(1, "10 кофе").contains("Неизвестная категория"));
        assertTrue(send(1, "/limit 50 кофе").contains("Неизвестная категория"));
        assertTrue(send(1, "/history").contains("кофе (удалена) — 80.00 ₽"));
        assertTrue(send(1, "/stats month").contains("кофе (удалена) — 80.00 ₽"));

        send(1, "/category add кофе");
        assertFalse(send(1, "120 кофе").contains("превышен"));
        String report = send(1, "/stats month");
        assertTrue(report.contains("кофе — 120.00 ₽"));
        assertTrue(report.contains("кофе (удалена) — 80.00 ₽"));
        assertTrue(report.contains("Всего: 200.00 ₽"));
    }

    @Test
    void separateChats() {
        send(1, "/category add спорт");
        assertFalse(send(2, "/categories").lines().anyMatch(line -> line.endsWith(" спорт")));
        assertTrue(send(2, "50 спорт").contains("Неизвестная категория"));
        send(2, "/category add спорт");
        send(1, "/category delete спорт");
        assertTrue(send(2, "50 спорт").contains("добавлен"));
    }

    @Test
    void invalidCategories() {
        send(1, "/category add кофе");
        for (String command : new String[]{"add КОФЕ", "add Еда", "add /тест", "add а;б",
                "rename кофе еда", "rename еда обед", "delete транспорт", "delete тест"}) {
            assertTrue(send(1, "/category " + command).startsWith("Ошибка"), command);
        }
        assertTrue(send(1, "/category add два слова").contains("/category add кофе"));
        assertTrue(send(1, "/categories").contains("кофе"));
    }

    @Test
    void oldFiles() throws IOException {
        Files.writeString(directory.resolve("1.txt"), "1;1000;FOOD;обед;" + LocalDate.now().atStartOfDay());
        Files.writeString(directory.resolve("1_FOOD.limit"), "5000");
        send(1, "/category add кофе");
        assertTrue(send(1, "15 еда").contains("Осталось на месяц: 25.00 ₽"));
        assertTrue(send(1, "/history").contains("обед"));
        assertTrue(send(1, "/stats month").contains("еда — 25.00 ₽"));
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
