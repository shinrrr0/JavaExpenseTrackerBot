package bot.model;

import java.util.List;

public record ExpenseCategory(String id, String title, String emoji, boolean deleted) {
    public static final ExpenseCategory FOOD = new ExpenseCategory("FOOD", "еда", "🍔", false);
    public static final ExpenseCategory TRANSPORT = new ExpenseCategory("TRANSPORT", "транспорт", "🚌", false);
    public static final ExpenseCategory ENTERTAINMENT = new ExpenseCategory("ENTERTAINMENT", "развлечения", "🎮", false);
    public static final ExpenseCategory SHOPPING = new ExpenseCategory("SHOPPING", "покупки", "🛍️", false);
    public static final ExpenseCategory EDUCATION = new ExpenseCategory("EDUCATION", "учёба", "📚", false);
    public static final ExpenseCategory HEALTH = new ExpenseCategory("HEALTH", "здоровье", "💊", false);
    public static final ExpenseCategory OTHER = new ExpenseCategory("OTHER", "другое", "📦", false);

    public static final List<ExpenseCategory> DEFAULTS = List.of(
            FOOD, TRANSPORT, ENTERTAINMENT, SHOPPING, EDUCATION, HEALTH, OTHER
    );

    public ExpenseCategory(String id, String title, boolean deleted) {
        this(id, title, "🏷️", deleted);
    }

    public String getTitle() {
        return deleted ? title + " (удалена)" : title;
    }

    public String getEmoji() {
        return emoji;
    }

    public static ExpenseCategory find(List<ExpenseCategory> categories, String title) {
        for (ExpenseCategory category : categories) {
            if (!category.deleted && category.title.equalsIgnoreCase(title)) {
                return category;
            }
        }

        return null;
    }
}
