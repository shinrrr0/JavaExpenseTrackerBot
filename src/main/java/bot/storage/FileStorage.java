package bot.storage;

import bot.model.Expense;
import bot.model.ExpenseCategory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.nio.charset.StandardCharsets;

public class FileStorage implements ExpenseStorage {

    private final Path dataDirectory;

    public FileStorage() throws IOException {
        this(Path.of("data"));
    }

    public FileStorage(Path dataDirectory) throws IOException {
        this.dataDirectory = dataDirectory;
        Files.createDirectories(dataDirectory);
    }

    private Path getLimitFile(long chatId, ExpenseCategory category) {
        return dataDirectory.resolve(chatId + "_" + category + ".limit");
    }

    @Override
    public long loadLimit(long chatId, ExpenseCategory category) throws IOException {
        Path path = getLimitFile(chatId, category);
        if (!Files.exists(path)) return 0;

        try {
            return Long.parseLong(Files.readString(path));
        } catch (NumberFormatException e) {
            throw new IOException("Некорректный лимит", e);
        }
    }

    @Override
    public void saveLimit(long chatId, ExpenseCategory category, long amount) throws IOException {
        Files.writeString(getLimitFile(chatId, category), Long.toString(amount));
    }

    public Path getUserFile(long chatId) {
        String filename = chatId + ".txt";
        return dataDirectory.resolve(filename);
    }

    public boolean hasUserFile(long chatId) {
        Path filename = getUserFile(chatId);
        return Files.exists(filename);
    }

    private String serialize(Expense expense) {
        return String.format(
                "%s;%s;%s;%s;%s",
                expense.id(),
                expense.amount(),
                expense.category(),
                expense.description(),
                expense.dateTime()
        );
    }

    private Expense deserialize(String line) {
        String[] parts = line.split(";", 5);
        return new Expense(
                Long.parseLong(parts[0]),
                Long.parseLong(parts[1]),
                ExpenseCategory.valueOf(parts[2]),
                parts[3],
                LocalDateTime.parse(parts[4])
        );
    }

    @Override
    public void saveExpenses(long chatId, List<Expense> expenses) throws IOException {
        Path path = getUserFile(chatId);

        List<String> lines = new ArrayList<>();
        for (Expense expense: expenses) {
            lines.add(serialize(expense));
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    @Override
    public List<Expense> loadExpenses(long chatId) throws IOException {
        if (!hasUserFile(chatId)) {
            return new ArrayList<>();
        }

        Path path = getUserFile(chatId);

        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        List<Expense> expenses = new ArrayList<>();

        for (String line: lines) {
            expenses.add(deserialize(line));
        }

        return expenses;
    }
}
