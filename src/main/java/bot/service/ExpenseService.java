package bot.service;

import bot.storage.ExpenseStorage;

import bot.model.Expense;
import bot.model.ExpenseCategory;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;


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

    public List<Expense> getExpenses(long chatId) throws IOException {
        return storage.loadExpenses(chatId);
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