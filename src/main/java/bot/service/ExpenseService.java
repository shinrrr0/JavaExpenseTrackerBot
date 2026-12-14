package bot.service;

import bot.storage.ExpenseStorage;

import bot.model.Expense;
import bot.model.ExpenseCategory;
import bot.model.ExpenseReport;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;


public class ExpenseService {

    private final ExpenseStorage storage;

    public ExpenseService(ExpenseStorage storage) {
        this.storage = storage;
    }

    public Expense addExpense(long chatId, long amount, ExpenseCategory category, String description) throws IOException {
        List<Expense> expenses = storage.loadExpenses(chatId);

        long max_id = 0;

        for (Expense expense : expenses) {
            if (expense.id() > max_id) {
                max_id = expense.id();
            }
        }

        long new_id = max_id + 1;

        Expense expense = new Expense(new_id, amount, category, description, LocalDateTime.now());
        expenses.add(expense);

        storage.saveExpenses(chatId, expenses);

        return expense;
    }

    public void setLimit(long chatId, ExpenseCategory category, long amount) throws IOException {
        storage.saveLimit(chatId, category, amount);
    }

    public Long getRemainingBudget(long chatId, Expense expense) throws IOException {
        long limit = storage.loadLimit(chatId, expense.category());
        if (limit == 0) return null;

        LocalDate date = expense.dateTime().toLocalDate();
        ExpenseReport report = getReport(chatId, date.withDayOfMonth(1), date);
        return limit - report.categories().getOrDefault(expense.category(), 0L);
    }

    public List<Expense> getExpenses(long chatId) throws IOException {
        return storage.loadExpenses(chatId);
    }

    public ExpenseReport getReport(long chatId, LocalDate start, LocalDate end) throws IOException {
        Map<ExpenseCategory, Long> categories = new EnumMap<>(ExpenseCategory.class);
        long total_amount = 0;
        Expense largest = null;

        for (Expense expense : getExpenses(chatId)) {
            LocalDate date = expense.dateTime().toLocalDate();
            if (date.isBefore(start) || date.isAfter(end)) continue;

            total_amount = Math.addExact(total_amount, expense.amount());
            categories.merge(expense.category(), expense.amount(), Long::sum);
            if (largest == null || expense.amount() > largest.amount()) {
                largest = expense;
            }
        }

        return new ExpenseReport(total_amount, categories, largest);
    }

    public long getTotalAmount(long chatId) throws IOException {
        List<Expense> expenses = getExpenses(chatId);
        long total_amount = 0;

        for (Expense expense: expenses) {
            total_amount += expense.amount();
        }

        return total_amount;
    }


}
