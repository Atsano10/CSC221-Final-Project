package storage;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Represents a user's annual income and expense budget.
 *
 * A budget contains the calendar year and a list of transactions.
 *
 * @param year the calendar year of the budget
 * @param transactions the income and expense transactions of that year
 * @author Ivan Chukharev
 * @author Nishat Salsabeel
 */
public record Budget(int year, List<BudgetTransaction> transactions) {

 /**
     * Creates a budget and verifies that every transaction belongs to its year.
     * @bug Fixed an issue where years outside the four-digit range
     * could be saved but could not be retrieved from storage (PFM-209).
     * @author Ivan Chukharev
     * @author Nishat Salsabeel
     */
    public Budget {
        if (year < 1000 || year > 9999) {
            throw new IllegalArgumentException("Budget year must be between 1000 and 9999.");
        }
        if (transactions == null) {
            throw new IllegalArgumentException("Transaction list cannot be null.");
        }

        List<BudgetTransaction> copy = new ArrayList<>(transactions.size());

        for (BudgetTransaction transaction : transactions) {
            if (transaction == null) {
                throw new IllegalArgumentException("Transaction cannot be null.");
            }
            if (transaction.date() == null ) {
             throw new IllegalArgumentException("Transaction date cannot be null.");
            }
            if (transaction.date().getYear() != year) {
                throw new IllegalArgumentException(
                        "Every transaction must belong to budget year " + year + ".");
            }
            copy.add(transaction);
        }

        copy.sort(Comparator.comparing(BudgetTransaction::date));
        transactions = List.copyOf(copy);
    }

  /**
     * Returns the number of transactions in this budget.
     *
     * @return transaction count
     *
     * @author  Ivan Chukharev
     */
    public int transactionCount() {
        return transactions.size();
    }

    /**
     * Returns the total income in whole dollars.
     *
     * @return sum of positive income amounts
     * @author  Ivan Chukharev
     */
    public long totalIncome() {
        return transactions.stream()
                .filter(transaction -> transaction.amount() > 0)
                .mapToLong(BudgetTransaction::amount)
                .sum();
    }

    /**
     * Returns the total expenses as a positive whole-dollar amount.
     *
     * @return absolute value of the sum of negative expense amounts
     * @author  Ivan Chukharev
     */
    public long totalExpenses() {
        return -transactions.stream()
                .filter(transaction -> transaction.amount() < 0)
                .mapToLong(BudgetTransaction::amount)
                .sum();
    }

    /**
     * Returns income minus expenses.
     *
     * @return net amount for the year
     * @author  Ivan Chukharev
     */
    public long netTotal() {
        return transactions.stream()
                .mapToLong(BudgetTransaction::amount)
                .sum();
    }
}
