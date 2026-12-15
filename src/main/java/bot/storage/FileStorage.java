package bot.storage;

import bot.model.Expense;
import bot.model.ExpenseCategory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    @Override
    public List<ExpenseCategory> loadCategories(long chatId) throws IOException {
        List<ExpenseCategory> categories = new ArrayList<>(ExpenseCategory.DEFAULTS);
        Path path = dataDirectory.resolve(chatId + ".categories");
        if (!Files.exists(path)) return categories;

        for (String line : Files.readAllLines(path)) {
            String[] parts = line.split(";", 3);
            if (parts.length != 3) throw new IOException("Некорректная запись категории");
            categories.add(new ExpenseCategory(parts[0], parts[1], Boolean.parseBoolean(parts[2])));
        }
        return categories;
    }

    @Override
    public void saveCategories(long chatId, List<ExpenseCategory> categories) throws IOException {
        List<String> lines = new ArrayList<>();
        for (ExpenseCategory category : categories) {
            if (ExpenseCategory.DEFAULTS.contains(category)) continue;
            lines.add("%s;%s;%s".formatted(category.id(), category.title(), category.deleted()));
        }
        Files.write(dataDirectory.resolve(chatId + ".categories"), lines);
    }

    private Path getLimitFile(long chatId, ExpenseCategory category) {
        return dataDirectory.resolve(chatId + "_" + category.id() + ".limit");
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
                expense.category().id(),
                expense.description(),
                expense.dateTime()
        );
    }

    private Expense deserialize(String line, Map<String, ExpenseCategory> categories) throws IOException {
        String[] parts = line.split(";", 5);
        ExpenseCategory category = categories.get(parts[2]);
        if (category == null) throw new IOException("Не найдена категория расхода");

        return new Expense(
                Long.parseLong(parts[0]),
                Long.parseLong(parts[1]),
                category,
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
        Map<String, ExpenseCategory> categories = new HashMap<>();
        for (ExpenseCategory category : loadCategories(chatId)) {
            categories.put(category.id(), category);
        }

        for (String line: lines) {
            expenses.add(deserialize(line, categories));
        }

        return expenses;
    }
}
