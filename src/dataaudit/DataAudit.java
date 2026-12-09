package dataaudit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import java.util.HashSet;
import java.util.HashMap;
import accounts.AccountManager;
import storage.Budget;
import storage.BudgetStorage;
import storage.BudgetTransaction;
import reports.Reports;

/**
 * Allows user to audit their data and see any potential anomalies and
 * categorize data
 * 
 * @author Hamet
 * @author Haoyang Liang
 * @author Javier
 * @author Joseph
 */
public class DataAudit {
    private final static double ANOMALYBOUND = 2.5;

    /**
     * Goes through data audit menu and asks the user what they want to do (exclude
     * categories, find dupes/anamolies)
     * 
     * @param budgetFile transaction data
     * @param scanner    shared scanner from whoever calls function
     *
     * @author Haoyang Liang
     */
    public static void runAudit(Budget budgetFile, Scanner scanner) {
        // check that the budget file is not empty
        if (budgetFile == null || budgetFile.transactions() == null) {
            System.err.println("Error: No budget data is available.");
            return;
        }

        // check that there are transactions to audit
        if (budgetFile.transactions().isEmpty()) {
            System.out.println("There are no transactions to audit.");
            return;
        }
        ArrayList<String> excludedCategories = new ArrayList<>();
        boolean running = true;
        while (running) {
            System.out.println("\n--------------------------------");
            System.out.println("1 | Choose excluded categories");
            System.out.println("2 | Find duplicates");
            System.out.println("3 | Find anomalies");
            System.out.println("4 | Go back");
            System.out.println("--------------------------------");
            System.out.print("Select: ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    excludedCategories = chooseExcludedCategories(scanner, excludedCategories);
                    System.out.println("Excluded categories:" + excludedCategories);
                    System.out.println();
                    break;

                case "2":
                    System.out.println("\nFinding duplicates...");
                    ArrayList<AuditFinding> duplicates = findDuplicates(budgetFile);
                    Reports.displayReport(Reports.formatAuditReport(duplicates));
                    budgetFile = removeFindings(budgetFile, duplicates, scanner);
                    System.out.println();
                    break;

                case "3":
                    System.out.println("\nFinding anomalies...");
                    ArrayList<AuditFinding> anomalies = findAnomalies(budgetFile, excludedCategories);
                    Reports.displayReport(Reports.formatAuditReport(anomalies));
                    budgetFile = removeFindings(budgetFile, anomalies, scanner);
                    System.out.println();
                    break;

                case "4":
                    running = false;
                    System.out.println("\nReturning to the previous menu.\n");
                    break;

                default:
                    System.out.println("Invalid choice. Please try 1-4.");
            }
        }
    };

    /**
     * Asks the user whether to remove every flagged transaction from their budget
     * file.
     * If they agree, a new budget without those transactions is saved over the
     * year's CSV file.
     *
     * Each finding removes exactly one matching transaction, so for duplicates
     * the first copy is kept and only the extra copies are deleted.
     *
     * @param budgetFile current transaction data
     * @param findings   flagged transactions (duplicates or anomalies)
     * @param scanner    shared scanner from whoever calls function
     * @return New budget file if saved else the original
     *
     * @author Hamet
     */
    private static Budget removeFindings(Budget budgetFile, ArrayList<AuditFinding> findings, Scanner scanner) {
        if (findings == null || findings.isEmpty()) {
            return budgetFile;
        }

        System.out.print("\nRemove all " + findings.size()
                + " flagged transaction(s) from your file? (y/n): ");
        String answer = scanner.nextLine().trim();
        if (!answer.equalsIgnoreCase("y")) {
            System.out.println("No changes were made to your file.");
            return budgetFile;
        }

        List<BudgetTransaction> remaining = new ArrayList<>(budgetFile.transactions());
        int removed = 0;
        for (AuditFinding finding : findings) {
            if (finding != null && remaining.remove(finding.transaction())) {
                removed++;
            }
        }

        Budget cleaned = new Budget(budgetFile.year(), remaining);
        try {
            if (!BudgetStorage.updateBudget(AccountManager.getCurrentUser(), cleaned)) {
                System.err.println("Could not find the budget file to update. No changes were saved.");
                return budgetFile;
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Could not save changes: " + e.getMessage());
            return budgetFile;
        }

        System.out.println("Removed " + removed + " transaction(s) and saved your file.");
        return cleaned;
    }

    /**
     * Finds duplicate transactions by checking whether they are equal.
     * Keeps the first occurrence and flags each additional copy.
     *
     * @param budgetFile Transaction data to check.
     * @return List of duplicate findings, excluding the first occurrence.
     *         Returns an empty list if there are no duplicates, the transaction
     *         list is empty, or the budget or transaction list is null.
     * 
     * @author Javier
     */
    public static ArrayList<AuditFinding> findDuplicates(Budget budgetFile) {
        ArrayList<AuditFinding> duplicates = new ArrayList<>();

        if (budgetFile == null || budgetFile.transactions() == null) {
            return duplicates;
        }

        HashSet<BudgetTransaction> seen = new HashSet<>();

        for (BudgetTransaction transaction : budgetFile.transactions()) {
            if (!seen.add(transaction)) {
                String reason = "The Duplicate of a previous transaction.";
                AuditFinding finding = new AuditFinding(transaction, transaction.toString(), FindingType.DUPLICATE,
                        reason);
                duplicates.add(finding);
            }
        }
        return duplicates;
    }

    /**
     * Finds outlier data for each category independently.
     * Excluded categories are skipped.
     * A transaction is flagged if its absolute amount is
     * above 2.5 times or below 1/2.5 of the category median.
     *
     * @param budgetFile transaction data
     * @param exclusion  categories to leave out of the anomaly check
     * @return list of anomaly entries, or an empty list for null inputs
     *
     * @author Hamet
     * @author Haoyang Liang
     * @bug Math.abs overflowed for the minimum int transaction amount (PFM-126)
     */

    public static ArrayList<AuditFinding> findAnomalies(Budget budgetFile, ArrayList<String> exclusion) {
        ArrayList<AuditFinding> anomalies = new ArrayList<>();
        if (budgetFile == null || budgetFile.transactions() == null) {
            return anomalies;
        }
        if (exclusion == null) {
            exclusion = new ArrayList<>();
        }

        HashMap<String, List<BudgetTransaction>> byCategory = new HashMap<>();
        for (BudgetTransaction transaction : budgetFile.transactions()) {
            boolean isExcluded= false;
            for(String excludedCategory : exclusion)
            {
                if(excludedCategory!=null && excludedCategory.equalsIgnoreCase(transaction.category()))
                {
                    isExcluded= true;
                    break;
                }
            }
            if(isExcluded)
            {
                continue; 
            }

            String category= transaction.category();
            if(!byCategory.containsKey(category))
            {
                byCategory.put(category, new ArrayList<>());
            }
            byCategory.get(category).add(transaction);
        }

        for (String category : byCategory.keySet()) {
            List<BudgetTransaction> group = byCategory.get(category);
            double median = medianAmount(group);
            double upperBound = ANOMALYBOUND * median;
            double lowerBound = median / ANOMALYBOUND;

            for (BudgetTransaction transaction : group) {
                long amount = Math.abs((long) transaction.amount());
                if (amount > upperBound || amount < lowerBound) {
                    String reason = String.format(
                            "Amount %d is out of normal range for %s (median %.2f, range %.2f - %.2f)",
                            transaction.amount(), category, median, lowerBound, upperBound);
                    anomalies.add(new AuditFinding(transaction, transaction.toString(), FindingType.ANOMALY, reason));
                }
            }
        }
        return anomalies;
    };

    /**
     * Finds the median of the absolute amounts in a list of transactions.
     *
     * @param group transactions from one category
     * @return median absolute amount
     *
     * @author Hamet
     * @bug Median overflowed for large transaction amounts (PFM-125)
     */
    private static double medianAmount(List<BudgetTransaction> group) {
        List<Long> amounts = new ArrayList<>();
        for (BudgetTransaction transaction : group) {
            amounts.add(Math.abs((long) transaction.amount()));
        }
        Collections.sort(amounts);

        int size = amounts.size();
        if (size % 2 == 0) {
            return (amounts.get(size / 2 - 1) + amounts.get(size / 2)) / 2.0;
        }
        return amounts.get(size / 2);
    }

    /**
     * Asks the user which categories to exclude from anomaly detection.
     * but selecting the same category again removes it from the exclusion list.
     * 
     * @param scanner  shared Scanner used for user input
     * @param excluded list of previously excluded categories
     * @return list of excluded categories
     * @author Joseph
     */
    public static ArrayList<String> chooseExcludedCategories(Scanner scanner, ArrayList<String> excluded) {
        String[] categories = { "Compensation", "Allowance", "Investments", "Other", "Home", "Utilities", "Food",
                "Appearance", "Work", "Education", "Transportation", "Entertainment", "Professional Services" };

        while (true) {
            System.out.println("\nEnter a category you want to add or remove:");
            System.out.println("--------------------------------");
            for (int i = 0; i < categories.length; i++) {
                String category = categories[i];
                if (excluded.contains(category)) {
                    System.out.printf("%2d | %s (Excluded)%n", i + 1, category);
                } else {
                    System.out.printf("%2d | %s%n", i + 1, category);
                }
            }
            System.out.println(" 0 | Done");
            System.out.println("--------------------------------");
            System.out.print("Select: ");
            String input = scanner.nextLine().trim();

            if (input.equals("0")) {
                break;
            }
            try {
                int choice = Integer.parseInt(input);
                if (choice < 1 || choice > categories.length) {
                    System.out.println("Invalid choice, Please try again");
                    continue;
                }
                String category = categories[choice - 1];
                if (excluded.contains(category)) {
                    excluded.remove(category);
                    System.out.println(category + " removed from exclusions.");
                } else {
                    excluded.add(category);
                    System.out.println(category + " excluded.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number");
            }
        }
        return excluded;
    }

    /**
     * This will print all strange transactions like duplicates or anomalys found
     * during the audit.
     * 
     * @param records list of flagged transactions
     * @param type    the type of audit being displayed
     * @author Joseph
     */
    public static void printFindings(ArrayList<AuditFinding> records, FindingType type) {
        System.out.println("=====  Data Audit Results  =====");

        if (type == null) {
            System.out.println("Error: Invalid audit type");
            return;
        }
        if (records == null) {
            System.out.println("Error: Aduit results are unavailable");
            return;
        }

        int count = 0;
        for (AuditFinding finding : records) {
            if (finding == null) {
                System.out.println("Warning: a null finding was ignored");
                continue;
            }
            if (finding.type() != type) {
                System.out.println("Warning: a finding with am unexpected type was ignored");
                continue;
            }
            count++;
            System.out.println();
            System.out.println("Finding #" + count);
            System.out.println("Transaction: " + finding.entry());
            System.out.println("Type: " + finding.type());
            System.out.println("Reason: " + finding.reason());
            System.out.println("----------------------------");
        }
        if (count == 0) {
            if (type == FindingType.DUPLICATE) {
                System.out.println("No duplicate transactions found");
            } else if (type == FindingType.ANOMALY) {
                System.out.println("No anomalous transaction found");
            }

        }
        System.out.println("Total findings is : " + count);
    }

    /**
     * One transaction flagged by the audit as a duplicate or an anomaly.
     *
     * @param transaction the flagged transaction, kept so it can be removed from
     *                    the budget file
     * @param entry       readable text of the transaction, used when printing
     *                    findings and in reports
     * @param type        whether the transaction is a duplicate or an anomaly
     * @param reason      explanation of why the transaction was flagged
     *
     * @author Hamet
     */
    public record AuditFinding(BudgetTransaction transaction, String entry, FindingType type, String reason) {
    };

    /**
     * Mark a transaction as a duplicate or anomaly/outlier
     * 
     * @author Hamet
     */
    public enum FindingType {
        DUPLICATE, ANOMALY
    };

}
