package storage;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Represents one income or expense transaction in an annual budget.
 *
 * @param date transaction date
 * @param category approved income or expense category
 * @param amount whole-dollar amount; income is positive and expenses are negative
 *
 * @author Ivan Chukharev
 * @author Nishat Salsabeel                      
 */
public record BudgetTransaction(LocalDate date, String category, int amount) {

    private static final String OTHER_CATEGORY = "Other";

    private static final Set<String> INCOME_CATEGORIES =
            Set.of("Compensation", "Allowance", "Investments");

    private static final Set<String> EXPENSE_CATEGORIES =
            Set.of("Home", "Utilities", "Food", "Appearance", "Work",
                    "Education", "Transportation", "Entertainment",
                    "Professional Services");
    
/** Maps lowercase category names to their standard spelling. 
* @author Nishat Salsabeel
*/
    private static final Map<String, String> CATEGORY_LOOKUP = buildCategoryLookup();
    
    /**
     * Creates a transaction after checking its basic data.
     *
     * Category matching is case-insensitive, and the category is stored
     * in its standard spelling (for example, "food" becomes "Food").
     *
     * "Other" may be either income or expense, so its sign is not restricted
     * by category. All other categories have a required sign.
     *
     * @author Ivan Chukharev
     * @author Nishat Salsabeel
     */
    public BudgetTransaction {
        if (date == null) {
            throw new IllegalArgumentException("Transaction date cannot be null.");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Category cannot be blank.");
        }
        if (amount == 0) {
            throw new IllegalArgumentException("Amount cannot be zero.");
        }

        String trimmed = category.trim();
        category = CATEGORY_LOOKUP.get(trimmed.toLowerCase(Locale.ROOT));

        if (category == null) {
            throw new IllegalArgumentException("Unapproved category: " + trimmed);
        }

        if (INCOME_CATEGORIES.contains(category) && amount < 0) {
            throw new IllegalArgumentException("Income amounts must be positive.");
        }

        if (EXPENSE_CATEGORIES.contains(category) && amount > 0) {
            throw new IllegalArgumentException("Expense amounts must be negative.");
        }
    }
    /**
     * Builds the case-insensitive lookup of approved categories.
     *
     * @return map from lowercase category name to standard spelling
     * @author Nishat Salsabeel
     */
    private static Map<String, String> buildCategoryLookup() {
        Map<String, String> lookup = new HashMap<>();
        for (String name : INCOME_CATEGORIES) {
            lookup.put(name.toLowerCase(Locale.ROOT), name);
        }
        for (String name : EXPENSE_CATEGORIES) {
            lookup.put(name.toLowerCase(Locale.ROOT), name);
        }
        lookup.put(OTHER_CATEGORY.toLowerCase(Locale.ROOT), OTHER_CATEGORY);
        return Map.copyOf(lookup);
    }
}

