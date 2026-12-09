package reports;

import java.util.ArrayList;
import java.util.List;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import storage.Budget;
import storage.BudgetTransaction;
import dataaudit.DataAudit.AuditFinding;
import dataaudit.DataAudit.FindingType;
import java.util.Locale;

/**
 * Formats reports to console or files so that everything is readable.
 *
 * @author Chime
 * @author Lhamu
 * @author Rehmil
 * @author Tasfia
 */

public final class Reports {

    /** 
     * Used to track monthly totals
     */
    private static final String[] MONTHS = {
        "January", "February", "March", "April",
        "May", "June", "July", "August",
        "September", "October", "November", "December"
    };

    
    
    /**
     * Colors and styles used to enhance the reports being printed
     * to the console. 
     */
	public static final String ANSI_RESET = "\u001B[0m";
	public static final String ANSI_BOLD = "\u001B[1m";
	public static final String ANSI_UNDERLINE = "\u001B[4m";
	public static final String ANSI_BLACK = "\u001B[30m";
	public static final String ANSI_RED = "\u001B[31m";
	public static final String ANSI_GREEN = "\u001B[32m";
	public static final String ANSI_YELLOW = "\u001B[33m";
	public static final String ANSI_BLUE = "\u001B[34m";
	public static final String ANSI_WHITE = "\u001B[37m";
    public static final String BG_BLACK = "\u001B[40m";

    
	
	/**
	 * Generates a formatted annual summary analysis report for the console.
	 * The report will have monthly income and expense totals, category totals,
	 * and overall budget performance (surplus or deficit). This is meant to be
	 * used by other modules.
	 *
	 * @param budget The annual budget being analyzed.
	 * @return A formatted annual summary report.
	 * @author Rehmil
	 * @author Lhamu
	 */
	public static String formatSummaryAnalysis(Budget budget) {
		return formatSummaryAnalysis(calculateSummary(budget));
	}
	

	
    /**
     * Monthly + annual totals as comma-separated values.
     * Keeps the existing negative expense totals in the helper;
     * presents their magnitude as a positive spending amount in the CSV.
	 * Not being used currently in the program.
     * 
     * @param budget The annual budget being analyzed.
     * @return A CSV file styled string that contains the financial summary
     * 		   analysis in terms of monthly totals.
     * @author Lhamu
     */
    public static String formatFinancialCsv(Budget budget) {
        return formatFinancialCsv(calculateSummary(budget));
    }

    
    
    /**
     * Creates an income/expense category breakdown in CSV format.
	 * Not being used currently in the program.
     * 
     * @param budget The budget that is going to be analyzed.
     * @return A CSV file styled string that contains the financial summary
     * 		   analysis in terms of categories total.
     * @author Lhamu
     */
    public static String formatCategoryCsv(Budget budget) {
        return formatCategoryCsv(calculateSummary(budget));
    }
    
    
    
    /**
     * Displays a report to the console.
     *
     * @param report The report to display.
     * @author Lhamu
     */
    public static void displayReport(String report) {
    	System.out.println(report);
    }


	
    /**
     * Exports a report to a non-CSV file.
     *
     * @param report The report to export.
     * @param fileName The name of the output file.
     * @author Lhamu
     */
    public static void exportReport (String report, String fileName) {
    	try (BufferedWriter writer = 
    			Files.newBufferedWriter(Path.of(fileName))){
    		writer.write(report);
    		
    	}catch (IOException e) {
    		System.err.println("Error exporting report.");
    		System.err.println("---------------------------------");
    		return;
    	}
    	System.out.println();
        System.out.println("Report exported successfully.");
        System.out.println("File: " + fileName);
        System.out.println("----------------------------------------");
        System.out.println();
    }

   

     /**
     * Creates a message that indicates that the current reporting
     * operation was cancelled. This method is not used internally in
     * our module but is meant to be used by other modules.
	 * Not being used currently in the program.
     *
     * @param operation Name of the cancelled operation.
     * @return A cancellation message.
     * @author Rehmil
     */
    public static String cancelStatement(String operation) {
		return "Operation Cancelled: " + operation;
	}
    
    

    /**
     * Exports monthly/annual and category CSV reports using one calculation.
	 * Not being used currently in the program.
     * 
     * @param budget The annual budget being analyzed.
     * @param financialFileName The file that contains the monthly/annual CSV reports.
     * @param categoryFileName The file that contains the category CSV reports.
     * @author Lhamu
     *
     * @bug Exporting a report to an existing .csv file previously saved the
     *      console report layout instead of comma-separated values (PFM-123).
     *      Fixed by generating proper CSV content before exporting.
     */
    public static void exportCsvReports(Budget budget,
            String financialFileName, String categoryFileName) {
        SummaryData data = calculateSummary(budget);
        exportReport(formatFinancialCsv(data), financialFileName);
        exportReport(formatCategoryCsv(data), categoryFileName);
    }

	/**	
	 * Generates an annual summary analysis report for file export
	 * based on the output file extension. 
	 * 
	 * .txt files will preserve the report layout without ANSI formatting codes 
	 *  Remove the ANSI color and formatting codes while keeping the original 
	 *  report layout.  
	 * 
	 * @param budget The annual budget being analyzed 
	 * @param fileName The name of the output file. 
	 * @return A formatted report without ANSI escape 
	 * @author Chime
	 * 
	 * @bug Exported report files contained visible ANSI formatting codes, 
	 * console-formatted text instead of comma-separated values (PFM-123)
     */
	
	public static String formatExportReport(Budget budget, String fileName) {
	
	// Finds ANSI codes that start with an escape character,
	// followed by an opening bracket, numbers or semicolons, and 'm'.
	 
	return formatSummaryAnalysis(budget).replaceAll("\u001B\\[[0-9;]*m", "");
	}
	
    /**
   	 * Generates a report that describes all the validation
   	 * errors and warnings in a budget file. This method is meant to be
   	 * used by other modules.
	 * Not being used currently in the program.
   	 * 
   	 * If validationErrors is null, the report indicates that 
   	 * validation results are unavailable. If the list is empty,
   	 * the report indicates no errors were found.
     *
     * @param validationErrors The warnings and errors generated by the
     * 						   Validation module.
     * @return A formatted validation report.
     * @author Chime
     */

   	public static String formatValidationReport(List<String> validationErrors) {
   		// Create a StringBuilder to construct the report
   		StringBuilder report = new StringBuilder();
   		String newline = System.lineSeparator();
   		int width = 60;
   		
   		String doubledash = "=".repeat(width);
   		String singledash = "-".repeat(width);
   		
   		// Report header 
   		String title = "PFM VALIDATION REPORT";
   		String subtitle = "Personal Finance Manager";
   		
   		report.append(doubledash).append(newline);
   		
   		report.append(ANSI_BLUE).append(ANSI_BOLD)
   			.append(String.format("%" + ((width + title.length()) / 2) + "s%n", title))
   			.append(ANSI_RESET).append(newline);

   		report.append(String.format("%" + ((width + title.length()) / 2) + "s%n", subtitle));

   		report.append(doubledash).append(newline).append(newline);

        // Validation status
   		String status;
   		String statusColor;
   		int issueCount = 0;
   		
   		if (validationErrors == null) {
   			status = "UNAVAILABLE";
   			statusColor = ANSI_RED;

   		} else if (validationErrors.isEmpty()) {
   			status = "NO ISSUES FOUND";
   			statusColor = ANSI_GREEN;
   			
   		} else {
   			status = "ISSUES DETECTED";
   			statusColor = ANSI_YELLOW;
   			issueCount = validationErrors.size();
   		}
   		
   		// Summary section
   		report.append(ANSI_BLUE).append(ANSI_BOLD)
   			.append("VALIDATION SUMMARY")
   			.append(ANSI_RESET).append(newline);
   		
   		report.append(singledash).append(newline);
   		report.append(String.format("%-22s : %s%n",
   									"Status", status));
   		
   		report.append(statusColor).append(status)
   			.append(ANSI_RESET).append(newline);
   		
   		if (validationErrors != null) {
   			report.append(String.format("%-22s : %d%n",
   										"Total Issues", issueCount));
   		}
   		
   		report.append(newline);
   		
   		// Validation details
   		if (validationErrors == null) {
   			report.append("Validation results are unavailable.")
   				.append(newline);
   		
   		} else if (validationErrors.isEmpty()) {
   			report.append(ANSI_GREEN)
   				.append("No validation errors or warnings found.")
   				.append(ANSI_RESET)
   				.append(newline);
   		
   		} else {
   			report.append(ANSI_BLUE).append(ANSI_BOLD)
   				.append("VALIDATION DETAILS")
   				.append(ANSI_RESET).append(newline);
   			
   			report.append(singledash).append(newline);
   			
   			for (int i = 0; i < validationErrors.size(); i++) {
   		
   				String issue = validationErrors.get(i);
   				
   				if (issue == null || issue.isBlank()) {
   					issue = "No description provided.";
   				}
   				
   				String issueColor = "";
   				if(issue.startsWith("ERROR:")) {
   					issueColor = ANSI_RED;
   				} else if (issue.startsWith("WARNING:")) {
   					issueColor = ANSI_YELLOW;
   				}
   				
   				report.append(String.format("%2d | ", i + 1))
   					.append(issueColor).append(issue)
   					.append(ANSI_RESET).append(newline);
   			}
   		}
   		
   		// Report footer
   		String footer = "END OF REPORT";
   		
   		report.append(newline);
   		report.append(doubledash).append(newline);
   		report.append(String.format("%" + ((width + title.length()) / 2) + "s%n", footer));
   		report.append(newline).append(doubledash);
   		
   		return report.toString();
   	}
	
		
   	
   	
	/**
	 * Title shown at the top of the audit report.
	 */
	private static final String AUDIT_TITLE = "DATA AUDIT REPORT";
	
	/**
	 * Placeholder for a dashed line. It is replaced with a real line once the
	 * report width is known, so the lines always match the widest row.
	 */
	private static final String AUDIT_DASHED_LINE = "<dashed line>";
	
	/**
	 * Table columns: #, Date, Category, Amount ($), Reason.
	 */
	private static final String AUDIT_ROW = "%3s  %-10s  %-21s %10s  %s";
	
	/**
	 * Regex for an entry like
	 * BudgetTransaction[date=2025-03-09, category=Transportation, amount=-127].
	 * Defined once here as a constant instead of being written inside the loop.
	 * .+ means each field must have at least one character.
	 */
	private static final String TRANSACTION_REGEX =
			"BudgetTransaction\\[date=.+, category=.+, amount=.+\\]";

	/**
	 * Regex for the ANSI color and style codes (the same pattern Chime uses in
	 * formatExportReport). The codes take up no space on the screen, so they
	 * are removed before measuring how wide a line looks.
	 */
	private static final String ANSI_CODE_REGEX = "\u001B\\[[0-9;]*m";



	/**
	 * Creates a report that contains the duplicates and
	 * anomalous entries identified during the data audit.
	 *
	 * The report uses the same colors as the validation report:
	 * blue bold for the title and section headings, green when nothing
	 * was found, yellow for duplicates and warnings, and red for anomalies
	 * or when the results are unavailable.
	 *
	 * @param findings The audit findings generated by the Data Audit module.
	 * @return A formatted audit report.
	 * @author Tasfia
	 * @author Chime
	 */
	public static String formatAuditReport(List<AuditFinding> findings) {
		// Collect the report lines first. The dividers are drawn at the end,
		// when we know how wide the widest line is.
		List<String> lines = new ArrayList<>();

		// No audit results were passed in.
		if (findings == null) {
			lines.add(ANSI_RED + "Audit results are unavailable." + ANSI_RESET);
			return buildAuditReport(lines);
		}
	
		// Count each type of finding, skipping null findings and null types.
		int duplicateCount = 0;
		int anomalyCount = 0;
		for (AuditFinding finding : findings) {
			if (finding == null || finding.type() == null) {
				continue;
			}
			switch (finding.type()) {
				case DUPLICATE -> duplicateCount++;
				case ANOMALY -> anomalyCount++;
			}
		}
	
		// The audit ran but found nothing.
		if (duplicateCount + anomalyCount == 0) {
			lines.add(ANSI_GREEN + "No duplicates or anomalies were found." + ANSI_RESET);
			return buildAuditReport(lines);
		}

		// The ternary operator picks the singular or plural word.
		// The color goes around the whole formatted line, so it does not
		// change the spacing that String.format() creates.
		lines.add(ANSI_YELLOW + ANSI_BOLD + String.format("Total findings: %d  (%d %s, %d %s)",
				duplicateCount + anomalyCount,
				duplicateCount, (duplicateCount == 1) ? "duplicate" : "duplicates",
				anomalyCount, (anomalyCount == 1) ? "anomaly" : "anomalies") + ANSI_RESET);
	
		// One counter for the whole report, so the anomalies continue
		// the numbering where the duplicates stopped.
		int nextNumber = 1;
		if (duplicateCount > 0) {
			nextNumber = appendFindingSection(lines, findings, FindingType.DUPLICATE, nextNumber);
		}
		if (anomalyCount > 0) {
			appendFindingSection(lines, findings, FindingType.ANOMALY, nextNumber);
		}
	
		return buildAuditReport(lines);
	}
	
	
	
	/**
	 * Adds one type of audit finding to the report as a table
	 * with lined-up columns and right-aligned amounts. This method is used
	 * internally and not meant to be used by other modules.
	 *
	 * @param lines The report lines built so far.
	 * @param findings The list of audit findings.
	 * @param type The type of findings to display.
	 * @param number The number to give the first finding in this section.
	 * @return The number to give the first finding in the next section.
	 * @author Tasfia
	 */
	private static int appendFindingSection(List<String> lines, List<AuditFinding> findings,
			FindingType type, int number) {
	
		// switch expression: no default is needed because both enum values are covered.
		String heading = switch (type) {
			case DUPLICATE -> "DUPLICATES";
			case ANOMALY -> "ANOMALIES";
		};

		// Duplicates are shown in yellow (like a warning) and
		// anomalies in red (like an error).
		String rowColor = switch (type) {
			case DUPLICATE -> ANSI_YELLOW;
			case ANOMALY -> ANSI_RED;
		};

		// Blank line, heading, then the column titles between two dashed lines.
		lines.add("");
		lines.add(ANSI_BLUE + ANSI_BOLD + heading + ANSI_RESET);
		lines.add(AUDIT_DASHED_LINE);
		lines.add(ANSI_BOLD
				+ String.format(AUDIT_ROW, "#", "Date", "Category", "Amount ($)", "Reason")
				+ ANSI_RESET);
		lines.add(AUDIT_DASHED_LINE);
	
		int unreadableAmounts = 0;
		for (AuditFinding finding : findings) {
			if (finding == null || finding.type() != type) {
				continue;
			}
	
			// Fallback text so the report never shows the word "null".
			String entry = (finding.entry() == null) ? "(no entry given)" : finding.entry();
			String reason = (finding.reason() == null) ? "(no reason given)" : finding.reason();
	
			// By default, show the whole entry in the Category column.
			String date = "-";
			String category = entry;
			String amountText = "-";
	
			// Duplicates and anomalies both store the transaction in the entry,
			// so the amount is read from there, not from the reason message.
			if (entry.matches(TRANSACTION_REGEX)) {
				// Remove "BudgetTransaction[" and "]", split into the three fields,
				// then keep the part after each "=".
				String[] fields = entry.replaceAll("BudgetTransaction\\[|\\]", "").split(", ");
				date = fields[0].split("=")[1];
				category = fields[1].split("=")[1];
				try {
					// Add commas to the amount (3200 -> 3,200).
					amountText = String.format("%,d", Integer.parseInt(fields[2].split("=")[1]));
				} catch (NumberFormatException e) {
					unreadableAmounts++;
				}
			} else {
				unreadableAmounts++;
			}
	
			lines.add(rowColor
					+ String.format(AUDIT_ROW, number, date, category, amountText, reason)
					+ ANSI_RESET);
			number++;
		}

		// Warn the reader instead of silently showing "-".
		if (unreadableAmounts > 0) {
			lines.add(ANSI_YELLOW
					+ String.format("Warning: %d %s in this section could not be read and %s shown as \"-\".",
					unreadableAmounts,
					(unreadableAmounts == 1) ? "amount" : "amounts",
					(unreadableAmounts == 1) ? "is" : "are")
					+ ANSI_RESET);
		}
	
		return number;
	}
	
	
	
	/**
	 * Puts the audit report together. The width of the dividers is set by
	 * the longest line (or the title), so the layout adjusts to the content.
	 * This method is used internally and not meant to be used by other modules.
	 *
	 * @param lines The report lines between the title and the closing divider.
	 * @return The finished audit report.
	 * @author Tasfia
	 * @author Chime
	 */
	private static String buildAuditReport(List<String> lines) {
		int width = AUDIT_TITLE.length();
		for (String line : lines) {
			// Skip the placeholder; only real lines decide the width.
			// The color codes are removed first because they are invisible
			// and would make a colored line look wider than it really is.
			int visibleLength = line.replaceAll(ANSI_CODE_REGEX, "").length();
			if (!line.equals(AUDIT_DASHED_LINE) && visibleLength > width) {
				width = visibleLength;
			}
		}
	
		// "%" + width + "s" makes a string of width spaces, then each space is replaced.
		String banner = String.format("%" + width + "s", "").replace(' ', '=');
		String dashedLine = String.format("%" + width + "s", "").replace(' ', '-');
	
		// Right-align the title so it ends just past the middle, which centers it.
		int titleEnd = (width - AUDIT_TITLE.length()) / 2 + AUDIT_TITLE.length();
		String centeredTitle = String.format("%" + titleEnd + "s", AUDIT_TITLE);
	
		StringBuilder sb = new StringBuilder();
		// The title is colored after centering, so the codes do not affect the spacing.
		sb.append(String.format("%s%n%s%n%s%n", banner,
				ANSI_BLUE + ANSI_BOLD + centeredTitle + ANSI_RESET, banner));
		for (String line : lines) {
			String text = line.equals(AUDIT_DASHED_LINE) ? dashedLine : line;
			sb.append(String.format("%s%n", text));
		}
		sb.append(banner);
		return sb.toString();
	}

    
    
    /** 
      * Holds the calculated annual totals. Financial calculations are
      * shared by console and CSV formatting. This record internally and not
      * meant to be used by other modules.
      *
      * @param year the budget year
      * @param monthlyIncome the income total of each month, January first
      * @param monthlyExpenses the expense total of each month (negative values), January first
      * @param monthlyNet the income plus expenses of each month, January first
      * @param incomeCategories the names of the income categories
      * @param incomeCategoryTotals the yearly total of each income category, in the order of incomeCategories
      * @param expensesCategories the names of the expense categories
      * @param expensesCategoryTotals the yearly total of each expense category (negative values), in the order of expensesCategories
      * @param totalIncome the total income of the year
      * @param totalExpenses the total expenses of the year (a negative value)
      * 
      * @author Rehmil
      * @author Lhamu 
      * 
	  * @bug If an amount was over the maximum int value, the report produced a negative
	  * 	 income total and an incorrect deficit in the report (PFM-124).
      */
    private record SummaryData(
            int year,
            long[] monthlyIncome,
            long[] monthlyExpenses,
            long[] monthlyNet,
            String[] incomeCategories,
            long[] incomeCategoryTotals,
            String[] expensesCategories,
            long[] expensesCategoryTotals,
            long totalIncome,
            long totalExpenses) {}
    
    
    
    /**
     * Holds all the calculations (monthly totals and category totals)
     * needed to create the financial summary analysis. This method is used
     * internally and not meant to be used by other modules.
     * 
     * @param budget The annual budget that is used to get calculations needed to
     * 		  		 make the financial summary analysis.
     * @return A record summaryData() that holds all the calculations for that
     * 		   specific year.
     * @author Rehmil
     * @author Lhamu
     */
    private static SummaryData calculateSummary(Budget budget) {
		// --- CALCULATIONS FOR REPORT ---
		
		// This is how we store monthly expenses and income. Value at
		// monthlyExpenses[0] is January's monthly expenses. The same
		// goes for monthlyIncome[].
		long[] monthlyExpenses = new long[12];
		long[] monthlyIncome = new long[12];
        long[] monthlyNet = new long[12];

		long totalExpenses = 0;
		long totalIncome = 0;
		
		// We track the expenses and income in terms of categories the same way
		// as we do by months.
		String[] expensesCategories = {
			"Home", "Utilities", "Food", "Appearance", "Work", "Education",
			"Transportation", "Entertainment", "Professional Services", "Other"
		};
		
		String[] incomeCategories = {
			"Compensation", "Allowance", "Investments", "Other"
		};
		
		long[] incomeCategoryTotals = new long[incomeCategories.length];
		long[] expensesCategoryTotals = new long[expensesCategories.length];
		
		List<BudgetTransaction> transactions = budget.transactions();
		int n = transactions.size();
		int month;
		
		for (int i = 0; i < n; ++i) {

			// For every line on the original CSV (transaction), we store its month by
			// storing the transaction's month as a number then subtracting 1 so it matches
			// each month's index in the 12 monthly totals arrays.
			BudgetTransaction t = transactions.get(i);
			month = (t.date().getMonthValue()) - 1;
			
			// Calculations for monthly income totals. ---
			// Every time the transaction has a + amount, we add the value to
			// the corresponding month.
			if (t.amount() > 0) {
				monthlyIncome[month] += t.amount();

				// Calculations for income category totals. ---
				// Go through the incomeCategories array to see which index place this
				// amount will be in. Once we find it and store it, we leave the loop.
				for (int j = 0; j < incomeCategories.length; ++j) {
					if (t.category().equals(incomeCategories[j])) {
						incomeCategoryTotals[j] += t.amount();
						break;
					}
				}
			}
			
			// Calculations for monthly income totals. ---
			// Repeat for expenses.
			else if (t.amount() < 0) {
				monthlyExpenses[month] += t.amount();
				
				// Calculations for expenses category totals. ---
				// Repeat for expenses.
				for (int j = 0; j < expensesCategories.length; ++j) {
					if (t.category().equals(expensesCategories[j])) {
						expensesCategoryTotals[j] += t.amount();
						break;
					}
				}
			}
		}
		
		// Calculations for monthly net. ---
		for (int i = 0; i < 12; ++i) {
            monthlyNet[i] = monthlyIncome[i] + monthlyExpenses[i];
		}
		
		
		// Calculations for the year's income and expenses totals. ---
		for (int i = 0; i < 12; ++i) {
			totalExpenses += monthlyExpenses[i];
			totalIncome += monthlyIncome[i];
		}
		
		
		return new SummaryData(
			budget.year(), monthlyIncome, monthlyExpenses, monthlyNet,
			incomeCategories, incomeCategoryTotals,
			expensesCategories, expensesCategoryTotals,
			totalIncome, totalExpenses);
    }
    
    

	/**
	 * Formats the console financial summary analysis report using already
	 * calculated summary totals. This method is used internally and is not meant
	 * to be used by other modules.
	 * 
	 * @param data A record of SummaryData that stores information of a year's
     * 		   budget.
	 * @return A formatted string that contains the financial summary analysis
	 * 		   for the console.
	 * @author Rehmil
	 * @author Lhamu
	 * 
	 * @bug Incorrect amount printed for Prof. Services in expenses section for
	 * 		category totals (PFM-161).
	 */
	private static String formatSummaryAnalysis(SummaryData data) {
		long[] monthlyIncome = data.monthlyIncome();
		long[] monthlyExpenses = data.monthlyExpenses();
		long[] monthlyNet = data.monthlyNet();
		String[] incomeCategories = data.incomeCategories();
		long[] incomeCategoryTotals = data.incomeCategoryTotals();
		String[] expensesCategories = data.expensesCategories();
		long[] expensesCategoryTotals = data.expensesCategoryTotals();
		long totalIncome = data.totalIncome();
		long totalExpenses = data.totalExpenses();

		// --- FORMATTING OF REPORT ---
				
		// Keeps the columns with money consistent. Allowing for
		// our report to handle amounts like $2,000,000,000,000.
		int MONEY_COLUMN_WIDTH = 20;
		
		StringBuilder report = new StringBuilder();
        String newLine = System.lineSeparator();

        String headerLine = "======================================================================================";
        String smallLine = "----------------------------------------";
        String largeLine = "--------------------------------------------------------------------------------------";

        long balance = totalIncome + totalExpenses;
        
        String status;
        String statusColor;
        if (balance > 0) {
            status = "SURPLUS";
            statusColor = ANSI_GREEN;
        } else if (balance < 0) {
            status = "DEFICIT";
            statusColor = ANSI_RED;
        } else {
            status = "BALANCED";
            statusColor = ANSI_BLUE;
        }

        // Report header ---
		report.append(headerLine).append(newLine + ANSI_BOLD + ANSI_YELLOW);
		report.append("                                        P F M").append(newLine);
		report.append("                               PERSONAL FINANCE MANAGER")
			  .append(newLine);
		
		report.append("                               ANNUAL STATEMENT // " + data.year())
			  .append(newLine);
		
        report.append(ANSI_RESET + headerLine).append(newLine).append(newLine + ANSI_BOLD + ANSI_YELLOW);

        // Financial summary --
        int summaryWidth = smallLine.length();
        int padding = (headerLine.length() - summaryWidth) / 2;
        String summaryPadding = " ".repeat(padding);

        String summaryRowFormat =
            "| %-15s %" + MONEY_COLUMN_WIDTH + "s |%n";

        report.append("                               << FINANCIAL SUMMARY >>")
              .append(ANSI_RESET + newLine);

        report.append(summaryPadding).append(smallLine).append(newLine);

        report.append(summaryPadding)
              .append(String.format(
                  summaryRowFormat,
                  "Income",
                  String.format("$%,d", totalIncome)
              ));

        report.append(summaryPadding)
              .append(String.format(
                  summaryRowFormat,
                  "Expenses",
                  String.format("$%,d", Math.abs(totalExpenses))
              ));

        report.append(summaryPadding).append("|--------------------------------------|").append(newLine);

        report.append(summaryPadding).append(String.format(
        	   summaryRowFormat,
               "Balance",
               String.format("%s$%,d",
            		  balance < 0 ? "-" : "",
                      Math.abs(balance))
         ));

        report.append(summaryPadding).append(smallLine).append(newLine);

        // Monthly overview --
		String monthlyRowFormat =
			    "| %-13s | %" + MONEY_COLUMN_WIDTH + "s | %" +
			    MONEY_COLUMN_WIDTH + "s | %" +
			    MONEY_COLUMN_WIDTH + "s |%n";
		
        report.append(newLine).append(newLine + ANSI_YELLOW + ANSI_BOLD);
        report.append("                                << MONTHLY OVERVIEW >>").append(ANSI_RESET + newLine);
        report.append(largeLine).append(newLine);
        report.append(String.format(monthlyRowFormat, "Month", "Income", "Expenses", "Net"));
        report.append("|---------------|----------------------|----------------------|----------------------|")
              .append(newLine);

        for (int i = 0; i < 12; i++) {

            report.append(String.format(
                    monthlyRowFormat,
                    MONTHS[i],
                    String.format("$%,d", monthlyIncome[i]),
                    String.format("$%,d",
                            Math.abs(monthlyExpenses[i])),
                    String.format("%s$%,d",
                            monthlyNet[i] < 0 ? "-" : "",
                            Math.abs(monthlyNet[i]))));
        }
        
        report.append(largeLine).append(newLine);

        // Category details --
        report.append(newLine).append(newLine + ANSI_BOLD + ANSI_YELLOW);
        report.append("                                << CATEGORY DETAILS >>").append(ANSI_RESET + newLine);
        report.append(summaryPadding).append(smallLine).append(newLine);

        // Income categories --
        String categoryRowFormat = "| %-16s%" + MONEY_COLUMN_WIDTH + "s |%n";
        
        report.append(summaryPadding).append("|" + ANSI_BOLD +"INCOME"+ ANSI_RESET + "                                |").append(newLine);

        for (int i = 0; i < incomeCategories.length; i++) {
            report.append(summaryPadding).append(String.format(categoryRowFormat,
                    incomeCategories[i],
                    String.format("$%,d",
                            incomeCategoryTotals[i])));
        }

        report.append(summaryPadding).append("|--------------------------------------|").append(newLine);

        // Expense categories --
        report.append(summaryPadding).append("|" + ANSI_BOLD + "EXPENSES" + ANSI_RESET + "                              |").append(newLine);
        
        for (int i = 0; i < expensesCategories.length; i++) {
        	report.append(summaryPadding);
        	if (expensesCategories[i] == "Professional Services") {
        		report.append(String.format(categoryRowFormat,
                        "Prof. Services",
                        String.format("$%,d",
                                Math.abs(expensesCategoryTotals[i]))));
        	}
        	else {
        		report.append(String.format(categoryRowFormat,
                    expensesCategories[i],
                    String.format("$%,d",
                    		Math.abs(expensesCategoryTotals[i]))));
        	}
        }

        // Final balance --
        report.append(summaryPadding).append(smallLine).append(newLine).append(newLine);

        report.append(summaryPadding).append(String.format("%-25s %14s%n",
                "TOTAL BALANCE",
                String.format("%s$%,d",
                        balance < 0 ? "-" : "",
                        Math.abs(balance))));

        report.append(summaryPadding).append(String.format("%-25s        %16s%n",
        			  "STATUS", ANSI_UNDERLINE + statusColor + status +  ANSI_RESET)).append(newLine);

        report.append(headerLine).append(newLine + ANSI_BOLD + ANSI_YELLOW);
        report.append("                                   END OF STATEMENT")
              .append(newLine).append(newLine + ANSI_RESET);

        return report.toString();
	}


    /**
     * Formats financial CSV from totals that have already been calculated. 
     * This method is used internally and is not meant to be by other modules.
	 * Not being used currently in the program.
     * 
     * @param data A record of SummaryData that stores information of a year's
     * 			   budget.
     * @return A CSV file styled string that contains the financial summary
     * 		   analysis in terms of monthly totals.
     * @author Lhamu
     */
    private static String formatFinancialCsv(SummaryData data) {
        StringBuilder csv = new StringBuilder();
        csv.append("Year,Month,Income,Expenses,Net\r\n");

        for (int i = 0; i < MONTHS.length; i++) {
            csv.append(data.year()).append(',')
               .append(MONTHS[i]).append(',')
               .append(data.monthlyIncome()[i]).append(',')
               .append(-data.monthlyExpenses()[i]).append(',')
               .append(data.monthlyNet()[i]).append("\r\n");
        }

        long annualNet = data.totalIncome() + data.totalExpenses();
        csv.append(data.year()).append(",Annual Total,")
           .append(data.totalIncome()).append(',')
           .append(-data.totalExpenses()).append(',')
           .append(annualNet).append("\r\n");

        return csv.toString();
    }

    
    /**
     * Formats category CSV from category totals that have already been calculated.
     * This is used internally and is not meant to be used by other modules.
	 * Not being used currently in the program.
     * 
     * @param data A record of SummaryData that stores information of a year's
     * 			   budget.
     * @return A CSV file styled string that contains the financial summary
     * 		   analysis in terms of category totals.
     * @author Lhamu
     */
    private static String formatCategoryCsv(SummaryData data) {
        StringBuilder csv = new StringBuilder();
        csv.append("Year,Type,Category,Amount\r\n");

        for (int i = 0; i < data.incomeCategories().length; i++) {
            csv.append(data.year()).append(",Income,")
               .append(data.incomeCategories()[i]).append(',')
               .append(data.incomeCategoryTotals()[i]).append("\r\n");
        }

        for (int i = 0; i < data.expensesCategories().length; i++) {
            csv.append(data.year()).append(",Expense,")
               .append(data.expensesCategories()[i]).append(',')
               .append(-data.expensesCategoryTotals()[i]).append("\r\n");
        }

        return csv.toString();
    }
}
