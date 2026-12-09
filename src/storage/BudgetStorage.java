package storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
* Provides CRUD operations for users' annual budgets.
 *
 * Each user has a directory under data/budgets, and each calendar year is
 * stored in one CSV file named YYYY.csv.
 *
 * @author 	Ivan Chukharev
 * @author  Nusra Zaman
 */
public final class BudgetStorage {

    /**
     * Prevents creating objects of this utility class.
     *
     * @author Ivan Chukharev
     */
    private BudgetStorage() {
    }

    /**
     * Loads a user's budget for a specified year.
     *
     * @param username account username
     * @param year budget year
     * @return loaded budget
     * @throws IOException if the file is missing or invalid
     * @author Ivan Chukharev
     */
    public static Budget loadBudget(String username, int year) throws IOException {
        Path file = BudgetFileManager.getFilePath(username, year);
        return BudgetFileManager.readCsvFile(file);
    }

    /**
     * Saves a budget. Existing data is not overwritten unless overwrite is true.
     *
     * @param username account username
     * @param budget budget to save
     * @param overwrite whether an existing year's file may be replaced
     * @return true if saved; false if the file already exists and overwrite is false
     * @throws IOException if writing fails
     * @author Ivan Chukharev
     */
    public static boolean saveBudget(String username, Budget budget,
            boolean overwrite) throws IOException {

        if (budget == null) {
            throw new IllegalArgumentException("Budget cannot be null.");
        }

        Path file = BudgetFileManager.getFilePath(username, budget.year());
        if (BudgetFileManager.fileExists(file) && !overwrite) {
            return false;
        }

        BudgetFileManager.writeCsvFile(budget, file);
        return true;
    }

    /**
     * Replaces an existing annual budget.
     *
     * @param username account username
     * @param budget updated budget
     * @return true if an existing budget was updated
     * @throws IOException if writing fails
     * @author Ivan Chukharev
     */
    public static boolean updateBudget(String username, Budget budget)
            throws IOException {

        if (budget == null) {
            throw new IllegalArgumentException("Budget cannot be null.");
        }

        Path file = BudgetFileManager.getFilePath(username, budget.year());
        if (!BudgetFileManager.fileExists(file)) {
            return false;
        }

        BudgetFileManager.writeCsvFile(budget, file);
        return true;
    }

    /**
     * Deletes one year's budget.
     *
     * @param username account username
     * @param year budget year
     * @return true if the budget file was deleted
     * @throws IOException if deletion fails
     * @author Ivan Chukharev
     */
    public static boolean deleteBudget(String username, int year) throws IOException {
        Path file = BudgetFileManager.getFilePath(username, year);
        return BudgetFileManager.deleteBudgetFile(file);
    }

    /**
     * Returns all years for which a user has budget files.
     *
     * @param username account username
     * @return ascending list of available years
     * @throws IOException if the user's budget directory cannot be read
     * @bug Fixed an issue where getAvailableYears() included year 0
     *   when a file named 0000.csv existed in the user's budget directory.
     *   Only years from 1000 to 9999 are now returned (PFM-169).
     * @author Ivan Chukharev
     */
    public static List<Integer> getAvailableYears(String username) throws IOException {
        // Validate username and get the user's directory through the path helper.
        Path samplePath = BudgetFileManager.getFilePath(username, 1000);
        Path directory = samplePath.getParent();

        if (!Files.isDirectory(directory)) {
            return List.of();
        }

        List<Integer> years = new ArrayList<>();
        try (Stream<Path> paths = Files.list(directory)) {
            paths.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.matches("\\d{4}\\.csv"))
                    .map(name -> Integer.parseInt(name.substring(0, 4)))
                    .filter(year -> year >= 1000 && year <= 9999)
                    .sorted()
                    .forEach(years::add);
        }
        return List.copyOf(years);
    }

    /**
     * Checks whether a user's budget exists for a year.
     *
     * @param username account username
     * @param year budget year
     * @return true if the annual CSV exists
     * @author Ivan Chukharev
     */
    public static boolean budgetExists(String username, int year) {
        try {
            return BudgetFileManager.fileExists(
                    BudgetFileManager.getFilePath(username, year));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Gets a budget if it exists.
     *
     * @param username account username
     * @param year budget year
     * @return budget, or null if it does not exist or cannot be read
     * @author Ivan Chukharev
     */
    public static Budget getBudget(String username, int year) {
        try {
            if (!budgetExists(username, year)) {
                return null;
            }
            return loadBudget(username, year);
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Deletes all annual budget CSV files belonging to a user
     * while preserving unrelated files and subdirectories.
     *
     * Budget files are moved to a temporary directory before
     * permanent deletion. If a move fails, previously moved
     * files are restored to their original locations.
     *
     * @param username account username
     * @return true if all budget files were removed or none existed
     * @throws IOException if staging or rollback fails
     * @author Ivan Chukharev
     * @author Nusra Zaman
     * @bug Prevents deletion of unrelated files (PFM-172).
     * @bug Fixed partial budget deletion when a file is locked
     *      or cannot be moved (PFM-207).
     */
    public static boolean deleteAllBudgets(String username) throws IOException {
        Path directory = BudgetFileManager.getFilePath(username, 1000).getParent();
    
        if (!Files.exists(directory)) {
            return true;
        }
    
        List<Path> budgetFiles;
    
        try (Stream<Path> paths = Files.list(directory)) {
            budgetFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString()
                    .matches("\\d{4}\\.csv"))
                    .filter(path -> Integer.parseInt(path.getFileName()
                    .toString().substring(0, 4)) >= 1000)
                    .sorted()
                    .toList();
        }
    
        if (budgetFiles.isEmpty()) {
            return true;
        }
    
        Path tempDirectory = Files.createTempDirectory(
                directory.getParent(), "budget-delete-");
    
        List<Path> movedFiles = new ArrayList<>();
    
        try {
            // Move all budget files before permanently deleting them.
            for (Path path : budgetFiles) {
                Path destination = tempDirectory.resolve(path.getFileName());
    
                Files.move(path, destination);
                movedFiles.add(path);
            }
    
        } catch (IOException e) {
            // Restore previously moved files if a move fails.
            for (Path path : movedFiles) {
                try {
                    Files.move(
                            tempDirectory.resolve(path.getFileName()),
                            path);
                } catch (IOException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
            }
    
            // Remove the temporary directory if rollback was successful.
            try {
                Files.deleteIfExists(tempDirectory);
            } catch (IOException cleanupError) {
                e.addSuppressed(cleanupError);
            }
    
            throw e;
        }
    
        // Permanently delete files only after all moves succeed.
        try {
            for (Path path : movedFiles) {
                Files.deleteIfExists(
                        tempDirectory.resolve(path.getFileName()));
            }
    
            Files.deleteIfExists(tempDirectory);
    
        } catch (IOException e) {
            // Budget removal has already been committed.
            System.err.println("Budget cleanup incomplete: "
                    + tempDirectory);
        }

        return true;
    }
}

