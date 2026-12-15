package bot.storage;

import bot.model.Expense;
import bot.model.ExpenseCategory;

import java.io.IOException;
import java.util.List;

public interface ExpenseStorage {

    List<ExpenseCategory> loadCategories(long chatId) throws IOException;

    void saveCategories(long chatId, List<ExpenseCategory> categories) throws IOException;

    List<Expense> loadExpenses(long chatId) throws IOException;

    void saveExpenses(long chatId, List<Expense> expenses) throws IOException;

    long loadLimit(long chatId, ExpenseCategory category) throws IOException;

    void saveLimit(long chatId, ExpenseCategory category, long amount) throws IOException;
}
