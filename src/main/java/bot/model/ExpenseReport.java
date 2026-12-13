package bot.model;

import java.util.Map;

public record ExpenseReport(
        long total_amount,
        Map<ExpenseCategory, Long> categories,
        Expense largest
) {}
