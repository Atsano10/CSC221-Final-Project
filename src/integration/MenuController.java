package integration;

import java.util.Scanner;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.List;

import accounts.AccountManager;
import dataaudit.DataAudit;
import reports.Reports;
import storage.AccountStorage;
import storage.Budget;
import storage.BudgetStorage;
import storage.BudgetTransaction;
import validations.CsvValidator;
import validations.InputValidator;
import validations.AccountValidator;

/**
  * Displays the main user menu and actions post authentication such as file reading
  *
  * @author Bilal Ansar
  * @author Apostolos Tsano
  * @author Junyu Chen
  */

class MenuController {

   /*
	* Local class scanner used for any time user input is required.
	* Only closed when program exits.
	*/
	static final Scanner input = new Scanner(System.in);

  /**
	* Starts the whole application by pointing where to start. 
	* The while loop only breaks when the user decides to choose Exit from the menu.
	* 
	* @param args command-line arguments
	* @throws IOException
	* 
	* @author Apostolos Tsano
	*/
	public static void main(String[] args)throws IOException{
		System.out.println("Welcome to Personal Finance Manager!");
		
		while (true) {
			displayMainMenu();
		}
	}

	
  	/** 
	* Prints the options available to the user for the main menu.
	*
	* @author Bilal Ansar
 	* @throws IOException when uploading a file through budget options and that file does not exist.
	*/
	static void displayMainMenu() throws IOException {
		if (AccountManager.getCurrentUser() == null) {
			System.out.println("-------------------");
			System.out.println("1 | Register");
			System.out.println("2 | Login");
			System.out.println("3 | Reset password");
			System.out.println("4 | Help");
			System.out.println("5 | Exit");
			System.out.println("-------------------");
			doMenuAction(getMenuSelection(5));
		} else {
			System.out.println("-------------------");
			System.out.println("1 | Budget actions");
			System.out.println("2 | Options");
			System.out.println("3 | Help");
			System.out.println("4 | Logout");
			System.out.println("5 | Exit");
			System.out.println("-------------------");
			doMenuAction(getMenuSelection(5));
		} 
	}
	
  /** 
    * Asks the user to choose a menu option anywhere from 1 to [number of menu options].
	* 
	* @param choices The number of choices the menu will have. This allows this function to be used for menus with varying choice sizes.
	* @return An int from 1 - [number of menu options] chosen by the user.
	* @bug An out of range menu number made the menu swallow the user's next input (PFM-122).
	* @author Bilal Ansar
	*/
	static int getMenuSelection(int choices) {
		int selection = 0;
		
		System.out.println("Select: ");
	
		while (true) {
			try {
				selection = input.nextInt();
				input.nextLine();
			} catch (InputMismatchException e) {
				System.err.println("Please pick a number from 1 to " + choices + ".");
				input.nextLine();
				continue;
			} 
			if (selection > choices || selection < 1) {
				System.err.println("Please pick a number from 1 to " + choices + ".");
				continue;
			} 
			return selection;
		}
	}

  /** 
    * If applicable, prints the next menu based on selection parameter,
    * otherwise does the relevant menu action by calling methods from other classes
	*
	* @param selection The selection the user made fetched by the getMenuSelection method
	* @author Bilal Ansar
 	* @throws IOException 
	*/
	static void doMenuAction(int selection) throws IOException {
		if (AccountManager.getCurrentUser() == null) {
			switch (selection) {
				case 1 -> handleRegister();
				case 2 -> handleLogin();
				case 3 -> handleChangePassword();
				case 4 -> handleHelp();
				case 5 -> handleExit();
			}
		} else {
			switch (selection) {
				case 1 -> handleBudgetActions();
				case 2 -> handleOptions();
				case 3 -> handleHelp();
				case 4 -> handleLogout();
				case 5 -> handleExit();
			}
		}
	}
	
  /**
	* 
    * Reads a file path from the user and checks if the file inputted exists. 
	*
	* @return The file path which is set by the user.
	* @bug A file with wrapped with quotes around it would crash with InvalidPathException (PFM-144).
	* @bug A path wrapped in two pairs of quotes crashes the upload (PFM-191).
	* 
	* @author Apostolos Tsano
    */
	static String promptForFilePath() {

		String path = input.nextLine().trim();
		
		// Removes every pair of quotes to make sure the path is the same as the one returned.
		while (path.length() >= 2 && path.startsWith("\"") && path.endsWith("\"")){
			path = path.substring(1, path.length()-1).trim(); // Trims the start and end.
		}
		
		if (!InputValidator.validateFilePath(path)) {
			System.err.println("\nThe file was not found.");
			return "";
		}
		return path;
	}
			
	
  /**
    * Calls this function if the user selects register. This method takes input from the user 
    * for username, password, security question, and answer. Then it passes these as parameters 
    * to the registerUser method from the AccountManager class.
    * @bug Registering a taken username with spaces around it showed an unknown error (PFM-193).
    *
    * @author Bilal Ansar
    */
	static void handleRegister() {
			String username = null;
			String password = null;
			String confirmPassword = null;
			String question = null;
			String answer = null;
		
		    System.out.println("--------------------------------------------------");
			System.out.println("Your username must have no spaces.");
			System.out.println("Your username must be no less than 3 characters.");
			System.out.println("Your username must be no more than 20 characters.");
		    System.out.println("--------------------------------------------------");

			while (true) {
				System.out.println("-------------------");
				System.out.println("Choose a username: ");
				System.out.println("-------------------");
				username = input.nextLine().trim();

				if (!AccountValidator.validateUserName(username)) {
					System.err.println("\nInvalid username. Try again.\n");
					continue;
				} if (AccountStorage.findUser(username)) {
					System.err.println("\nThe username you entered is taken. Try again.\n");
					continue;
				} break;
			}

		    System.out.println("-------------------------------------------------");
			System.out.println("Your password must be no less than 8 characters.");
			System.out.println("Your password must contain one number.");
			System.out.println("Your password must contain one letter.");
		    System.out.println("-------------------------------------------------");
			
			while (true) {
				System.out.println("-------------------");
				System.out.println("Choose a password: ");
				System.out.println("-------------------");
				password = input.nextLine();

				if (!AccountValidator.validatePassword(password)) {
					System.err.println("\nInvalid password. Try again.\n");
					continue;
				}

				System.out.println("-----------------------");
				System.out.println("Confirm your password: ");
				System.out.println("-----------------------");
				confirmPassword = input.nextLine();
				
				if (!password.equals(confirmPassword)) {
					System.err.println("\nYour passwords do not match. Try again.\n");
					continue;
				} break;
			}

		    System.out.println("-------------------------------------------------");
			System.out.println("Your question must be no less than 5 characters.");
		    System.out.println("-------------------------------------------------");
		
			while (true) {	
				System.out.println("------------------------");
				System.out.println("Pick a secret question: ");
				System.out.println("------------------------");
				question = input.nextLine();

				if (!AccountValidator.validateQuestion(question)) {
					System.err.println("\nInvalid question. Try again.\n");
					continue;
				} break;
			}
		
			System.out.println("-----------------------------------------------");
			System.out.println("Your answer must be no less than 2 characters.");
			System.out.println("-----------------------------------------------");
			
			while (true) {
				System.out.println("-------------------------------------------");
				System.out.println("Enter the answer for your secret question: ");
				System.out.println("-------------------------------------------");
				answer = input.nextLine();

				if (!AccountValidator.validateSecretAnswer(answer)) {
					System.err.println("\nInvalid answer. Try again.\n");
					continue;
				} break;
			}
			
			if (AccountManager.registerUser(username, password, question, answer)) {
				System.out.println("\nAccount created! You are now logged in.\n");
				System.out.println("Welcome, " + AccountManager.getCurrentUser() + "!");
				return;
			} else {
				System.err.println("\nAn unknown error occured. Your account was not created.\n");
				return;
			}
	}

  /**
    * This will print a help menu to explain the function of the program.
	*
	* @author Junyu Chen
	*/
	static void handleHelp() {
		System.out.println("\n===== HELP MENU =====\n");
		System.out.println("Personal Finance Manager helps you track and manage your budget.");
		
		if (AccountManager.getCurrentUser() == null) {
			System.out.println("\n- Register: Create a new account with username, password and secret question.");
			System.out.println("- Login: Sign into your existing account.");
			System.out.println("- Reset password: Reset the password of an existing account using your username and secret answer.");
			System.out.println("- Help: Show this help information.");
			System.out.println("- Exit: Close the program.\n");
		} else {
			System.out.println("\n- Budget actions: Upload CSV budget files, generate reports or audits, and delete uploaded budgets.");
			System.out.println("- Options: Change your password or delete your account.");
			System.out.println("- Help: Show this help information.");
			System.out.println("- Logout: Logout of your account.");
			System.out.println("- Exit: Logout and close the program.");

			System.out.println("\nCSV file requirements:");
			System.out.println("- The header must be: Date,Category,Amount");
			System.out.println("- All transactions in one file must belong to the same year.");
			System.out.println("\n=====================\n");
		}
	}
	
  /**
	* Prints the options available to the currently logged in user.
	*
	* Change password will call handleChangePassword()
	* Delete account will call handleDeleteAccount()
	* Logout will call handleLogout()
	*
	* @author Bilal Ansar
	*/
	static void handleOptions() {
		System.out.println("--------------------");
		System.out.println("1 | Change password");
		System.out.println("2 | Delete account");
		System.out.println("3 | Go back");
		System.out.println("--------------------");

		int selection = getMenuSelection(3);

		switch (selection) {
			case 1 -> handleChangePassword();
			case 2 -> handleDeleteAccount();
		}
		return;
	}
	
    /**
    * Handles user login, by prompting the user for username and password. Uses AccountManager
	* to check credentials and if valid sets the current user and returns to main menu, 
	* otherwise shows error message.
    *
	* @author Junyu Chen
	*/
	static void handleLogin() {
		System.out.println("----------------");
		System.out.println("Enter username: ");
		System.out.println("----------------");
		String username = input.nextLine().trim();

		if (!AccountStorage.findUser(username)) {
			System.err.println("\nThere is no account with the specified username.\n");
			return;
		}
		
		System.out.println("----------------");
		System.out.println("Enter password: ");
		System.out.println("----------------");
		String password = input.nextLine();

		if (!AccountManager.signIn(username, password)) {
			System.err.println("\nIncorrect password.\n");
			return;
		}
			
		System.out.println("\nLogin successful!\n");
		System.out.println("Welcome, " + AccountManager.getCurrentUser() + "!");
	}

  /**
	* This will print the budget options avaliable to the user.
	*
    * Upload a budget file will call handleReadFile()
    * Generate a report will call handleLoadYear()
    * Check a year will call handleAudit()
    * Delete a budget will call handleDeleteYear()
	*
	* @author Bilal Ansar
	*/
	static void handleBudgetActions() throws IOException {
		System.out.println("\n-------------------------");
		System.out.println("1 | Upload a budget file");
		System.out.println("2 | Generate a report");
		System.out.println("3 | Generate an audit");
		System.out.println("4 | Delete a budget");
		System.out.println("5 | Go back");
		System.out.println("-------------------------");
		
		int selection = getMenuSelection(5);
		
		switch (selection) {
			case 1 -> handleReadFile();
			case 2 -> handleLoadYear();
			case 3 -> handleAudit();
			case 4 -> handleDeleteYear();
		} return;
	}

 	/**
     * Lists the current user's saved budget years as a numbered menu and lets them pick one.
     *
     * @return The year the user picked, or -1 if they dont have budgets or if the budgets could not be read.
     *
     * @author Apostolos Tsano
     */
    static int selectBudgetYear() {
            List<Integer> years;
            try {
                    years = BudgetStorage.getAvailableYears(AccountManager.getCurrentUser()); // Returns all the years of YYYY files.
					
            } catch (IOException e) {
                    System.err.println("\nThe budgets you saved could not be read.\n");
                    return -1;
            }
            if (years.isEmpty()) {
                    System.err.println("\nYou have not uploaded any budgets.\n");
                    return -1;
            }
		    System.out.println("--------------");
            System.out.println("Your budgets:");
            for (int i = 0; i < years.size(); i++) {
                    System.out.println((i + 1) + " | " + years.get(i));
            }
		    System.out.println("--------------");
            int selection = getMenuSelection(years.size());
            return years.get(selection - 1);
    }
	
	/**
	 * This will skip blank lines to find the header line of the to-be-read file.
	 *
	 * @author Bilal Ansar
	*/
	static String readNonBlankLine(BufferedReader br) throws IOException {
	    String line;
	    while ((line = br.readLine()) != null) {
	        if (!line.isBlank()) {
	            return line;
	        }
	    }
	    return null;
	}
	
	/**
     * Handles reading data from a user-specified file.
     *
     * Gets the file path from {@link #promptForFilePath()}.
     * Reads the file line by line, parses year, category and amount to store them in a objects from the Storage modules' classes.
     * If the file cannot be found, displays an error message.
     *
     * @see #promptForFilePath()
	 *
	 * @bug Upload ended with no message or with "The file does not exist." when the CSV was not UTF-8 (PFM-182).
	 * @bug Upload crashed with NumberFormatException when an amount had a space before or after it (PFM-104).
	 * @bug Upload crashed with ArrayIndexOutOfBoundsException when a row had less than three columns (PFM-105).
	 * @bug Uploading a year that already existed did nothing but still said the upload succeeded (PFM-117).
	 * @bug Upload accepted a row with an extra comma at the end (PFM-185).
	 * @bug Blank lines at the end of a CSV were reported as bad rows (PFM-187).
	 * @bug Upload accepted a file whose name was not YYYY.csv or did not match the year of its dates (PFM-186). 
	 * @bug Upload crashed with AccessDeniedException when the saved budget file was read-only (PFM-181).
	 *
	 * @author Junyu Chen
     */
	static void handleReadFile() throws IOException {
		
		String skipRowPrompt = "Typing 'yes' will skip this row and continue.\nTyping 'no' will abandon the file read.";

		System.out.println("-------------------------------");
		System.out.println("Enter your budget file's name:");
		System.out.println("-------------------------------");
		String path = promptForFilePath();

		// Stop if the path is not valid.
		if (path.isEmpty()) {
			return;
		}
		
		Path file = Path.of(path);
		String fileName = file.getFileName().toString();
		if (!fileName.matches("\\d{4}\\.csv")){
			System.err.println("\nThe file name must be in the correct form, YYYY.csv\n");
			return;
		}
		String fileYear = fileName.substring(0,4);
		String line;
		String header = null;
		String category = null;
		int year = 0;
		int month = 0;
		int day = 0;
		int amount = 0;
		String firstRowYear = null;
		int count = 0;
		boolean overwrite = false;
		
		List<BudgetTransaction> transactions = new ArrayList<>();
		
		try (BufferedReader br = Files.newBufferedReader(file)) {
			
			System.out.println("\nFile successfully found!");
			System.out.println("Reading file...\n");
			
			header = readNonBlankLine(br);
			
			if (!CsvValidator.validateHeader(header)) {
				System.err.println("\nThe file's header is not valid.\n");
				return;
			}
			
		} catch (IOException e) {
			System.err.println("\nCannot read the file. Please ensure the CSV is saved as UTF-8.\n");
			return;
		}
			 
		try (BufferedReader br = Files.newBufferedReader(file)) {
			 
			readNonBlankLine(br);
			
			while ((line = br.readLine()) != null) {
				
			if (line.isBlank()) {
				continue;
			}

			// Trims everything into different parts noted by commas.
			String[] parts = line.split(",",-1);
				
			for (int i = 0; i < parts.length; i++) {
				parts[i] = parts[i].trim();
			}

			// Checks if it has exactly 3 columns.
			if (parts.length != 3) {
				System.err.println("\nThe row format is invalid at: " + line);
				System.out.println("\nWould you like to skip this row and continue?\n");
				System.out.println(("-").repeat(46));
				System.out.println(skipRowPrompt);
				System.out.println(("-").repeat(46));
				if (!isYes()) { 
					System.out.println("\nThe file read was abandoned.\n");
					return; 
				}
				continue;
			}

			if (!CsvValidator.validateDate(parts[0])) {
				System.err.println("\nThe date is invalid at: " + line);
				System.out.println("\nWould you like to skip this row and continue?\n");
				System.out.println(("-").repeat(46));
				System.out.println(skipRowPrompt);
				System.out.println(("-").repeat(46));
				if (!isYes()) { 
					System.out.println("\nThe file read was abandoned.\n");
					return; 
				}
				continue;
			}

			// After date is validated, split the date into three parts (month, day, and year).
			String[] tempDate = parts[0].split("/");
			
			if (!InputValidator.validateYear(tempDate[2])) {
				System.err.println("\nThe year is invalid at: " + line);
				System.out.println("\nWould you like to skip this row and continue?\n");
				System.out.println(("-").repeat(46));
				System.out.println(skipRowPrompt);
				System.out.println(("-").repeat(46));
				if (!isYes()) { 
					System.out.println("\nThe file read was abandoned.\n");
					return; 
				} 
				continue;
			}
			
			if (!CsvValidator.validateCategory(parts[1])) {
				System.err.println("\nThe category is invalid at: " + line);
				System.out.println("\nWould you like to skip this row and continue?\n");
				System.out.println(("-").repeat(46));
				System.out.println(skipRowPrompt);
				System.out.println(("-").repeat(46));
				if (!isYes()) { 
					System.out.println("\nThe file read was abandoned.\n");
					return; 
				} 
				continue;
			}
			
			if (!CsvValidator.validateAmount(parts[2], parts[1])) {
				System.err.println("\nThe amount is invalid at: " + line);
				System.out.println("\nWould you like to skip this row and continue?\n");
				System.out.println(("-").repeat(46));
				System.out.println(skipRowPrompt);
				System.out.println(("-").repeat(46));
				if (!isYes()) { 
					System.out.println("\nThe file read was abandoned.\n");
					return; 
				} 
				continue;
			}
			
			category = parts[1];
			amount = Integer.parseInt(parts[2]); 
			
			// Assigns the date of the first row to a variable.
			// Incrementing count here also avoids giving an overwrite message multiple times.
			if (count == 0) { 
				firstRowYear = tempDate[2];
				count++;
				if(!firstRowYear.equals(fileYear)){ // This is so a wrongly named file stops before doing unnecessary checks.
					System.err.println("\nThe file name says " + fileYear + " but the dates in the file are from " 
					+ firstRowYear + ". The name must match the year of the dates.\n");
                    return;
				}
			// File read is abandoned if the year in the second row does not match the year in the first.
			} else { 
				if (!firstRowYear.equals(tempDate[2])) { 
					System.err.println("\nThere are conflicting years in your file. Each file must have data from only one year.\n");
					return; 
				}
			}
			
			year = Integer.parseInt(tempDate[2]);

			// Check if a budget for the year in the first row already exists before doing anything else.
			if (BudgetStorage.budgetExists(AccountManager.getCurrentUser(), year) && count == 1) {
				System.err.println("\nA budget already exists with the year " + year + ".");
				System.out.println("\nWould you like to overwrite the previously saved budget?\n");
				System.out.println(("-").repeat(60));
				System.out.println("Typing 'yes' will overwrite the old budget with the new one.\nTyping 'no' will abandon the file read.");
				System.out.println(("-").repeat(60));
				if (!isYes()) { 
					System.out.println("\nThe file read was abandoned.\n");
					return; 
				} count++;
				overwrite = true;
			}
			
			
			
			month = Integer.parseInt(tempDate[0]);
			day = Integer.parseInt(tempDate[1]);

			// Turn the temporary date into a LocalDate object since BudgetTransaction constructor expects LocalDate
			LocalDate date = LocalDate.of(year, month, day);
			 
			storage.BudgetTransaction transaction = new storage.BudgetTransaction(date, category, amount);
	
			transactions.add(transaction);
			
			}
			 
		} catch (IOException e) {
			System.err.println("\nCannot read the file. Please ensure the CSV is saved as UTF-8.\n");
			return;
		}
		
		if (transactions.isEmpty()) {
			System.err.println("\nThere were no valid rows in the uploaded file.\n");
			return;
		}
		
		Budget budget = new Budget(year, transactions);
        try {
            BudgetStorage.saveBudget(AccountManager.getCurrentUser(), budget, overwrite);
            System.out.println("\nYour file was uploaded successfully!\n");
        } catch (IOException e) {
             System.err.println("\nFailed to save budget: the file may be read-only or inaccessible.\n");
             return;
        }
	}

  /**
	* This will call the runAudit method from the Data Audit module
	*
	* @author Bilal Ansar
	*/
	static void handleAudit() {
		System.out.println(("-").repeat(58));
		System.out.println("For which budget would you like to generate an audit for?");
		System.out.println(("-").repeat(58));
		
		int targetYear = selectBudgetYear(); // Now lists the users budgets so they can directly pick one.
		if (targetYear == -1){ // This is for when no year is picked.
			return;
		}
		
		Budget budgetToAudit = BudgetStorage.getBudget(AccountManager.getCurrentUser(), targetYear);
		
		if (budgetToAudit == null) {
			System.err.println("\nThere is no data for the specified year.\n");
			return;
		}
		
		System.out.println("\nFile loaded successfully!");
		DataAudit.runAudit(budgetToAudit, input);
	}
	
  /**
    * Asks the user to pick from their list of saved budgets.
	* 
	* Then builds a report for the year selected, and tells the user if it could not be loaded.
	*  
	* @bug Exporting a report only worked when the file already existed (PFM-184).
	* @bug Exporting a report replaced an existing file without asking (PFM-174).
    *
    * @author Bilal Ansar
	* @author Apostolos Tsano
    */
	static void handleLoadYear() {
		System.out.println(("-").repeat(58));
		System.out.println("For which budget would you like to generate a report for?");
		System.out.println(("-").repeat(58));
		// Picks from guranteed years.
		int targetYear = selectBudgetYear(); 
		if (targetYear == -1) {
			return;
		}

		Budget budgetToLoad = BudgetStorage.getBudget(AccountManager.getCurrentUser(), targetYear);
		
		if (budgetToLoad == null) {
			System.err.println("\nThe budget for the year " + targetYear + " could not be loaded.\n");
			return;
		}
		
		System.out.println("Would you like to view your report or save it to a file?");
		System.out.println(("-").repeat(21));
		System.out.println("1 | View it here");
		System.out.println("2 | Save it to a file");
		System.out.println(("-").repeat(21));
		
		int selection = getMenuSelection(2);
		
		switch (selection) {
			case 1: 
				System.out.println("\nHere is your report: \n");
				Reports.displayReport(Reports.formatSummaryAnalysis(budgetToLoad));
				break;
			case 2:
				String path = Path.of("PFM_report_" + targetYear + ".txt").toAbsolutePath().toString();
				 if (Files.exists(Path.of("PFM_report_" + targetYear + ".txt"))) {
				        System.out.println("\nThis file already exists. Overwrite it? y/n");
				        if (!isYes()) {
				            System.out.println("\nExport cancelled.\n");
				            return;
				        }
				    }
				Reports.exportReport(Reports.formatExportReport(budgetToLoad, path), path);
				break;
		} return;
	}

  /**
    * Lets the user pick from his saved budgets. 
	* 
	* Asks the user to confirm before any deletion, and notifies the user when a budget gets deleted.
    *
	* @bug Deleting a budget crashed with AccessDeniedException when the saved budget file was read-only (PFM-181).
    * @author Junyu Chen
	* @throws IOException 
    */
	static void handleDeleteYear() throws IOException {
		int targetYear = selectBudgetYear();
		if (targetYear == -1){
			return;
		}
		
		System.out.println("Are you sure you want to delete the budget for the year " + targetYear + "? y/n");
		if (!isYes()) {
			return;
		}
		
		if (BudgetStorage.budgetExists(AccountManager.getCurrentUser(), targetYear)) {
        try {
            BudgetStorage.deleteBudget(AccountManager.getCurrentUser(), targetYear);
            System.out.println("\nThe budget for the year " + targetYear + " was successfully deleted.\n");
        } catch (IOException e) {
            System.err.println("\nFailed to delete budget: the file may be read-only or inaccessible.\n");
            return;
        }
        } else {
        System.err.println("\nYour budget could not be deleted.\n");
        }
	}

 /**
   * Handles changing the current user's password.
   *
   * If not logged in, lets user reset password with account username and security answer.
   * If logged in, lets user choose to verify with current password or security answer.
   * Calls AccountManager.changePassWithCurr or changePassWithAns accordingly.
   *
   * @bug There was no way to reset a forgotten password (PFM-183).
   *
   * @author Junyu Chen
   * @author Bilal Ansar
   */
	static void handleChangePassword() {
		String username = AccountManager.getCurrentUser();
		String newPassword = "";
		
		if (username == null) {
			System.out.println("----------------");
			System.out.println("Enter username: ");
			System.out.println("----------------");
			username = input.nextLine().trim();

			if (!AccountStorage.findUser(username)) {
				System.err.println("\nThere is no account with the specified username.\n");
				return;
			}
			
			AccountStorage.StoredUser user = AccountStorage.getUserInfo(username);
			
			System.out.println(user.question());
			String answer = input.nextLine();
			
			if (!AccountManager.verifySecurity(username, answer)) {
				System.err.println("\nIncorrect answer for your security question.\n");
				return;
			}
			
			System.out.println("-------------------------------------------------");
			System.out.println("Your password must be no less than 8 characters.");
			System.out.println("Your password must contain one number.");
			System.out.println("Your password must contain one letter.");
			System.out.println("-------------------------------------------------");
			
			while (true) {
				System.out.println("-------------------------");
				System.out.println("Enter your new password: ");
				System.out.println("-------------------------");
				newPassword = input.nextLine();
				
				if (!AccountValidator.validatePassword(newPassword)) {
					System.err.println("\nInvalid password. Try again.\n");
					continue;
				}

				System.out.println("---------------------------");
				System.out.println("Confirm your new password: ");
				System.out.println("---------------------------");
				String confirmPassword = input.nextLine();

				if (!newPassword.equals(confirmPassword)) {
					System.err.println("\nYour passwords do not match. Try again.\n");
					continue;
				} break;
			} 
			AccountManager.changePassWithAns(username, answer, newPassword);
			System.out.println("\nThe password for user '" + username + "' was successfully updated!\n");
			return;
		}
		
		System.out.println("\nChoose verification method:");
		System.out.println("---------------------------------");
		System.out.println("1 | Use current password");
		System.out.println("2 | Use security question answer");
		System.out.println("---------------------------------");
		int selection = getMenuSelection(2);

		String credential;
		boolean useSecurityAnswer = (selection == 2);

		if (useSecurityAnswer) {
			String question = AccountManager.getSecurityQuestion();
			if (question == null) {
				System.err.println("\nCannot retrieve security question.\n");
				return;
			}
			System.out.println(question);
			credential = input.nextLine();
			if (!AccountManager.verifySecurity(username, credential)) {
				System.err.println("\nIncorrect answer for your security question.\n");
				return;
			}
		} else {
			System.out.println("-----------------------------");
			System.out.println("Enter your current password: ");
			System.out.println("-----------------------------");
			credential = input.nextLine();
		}

		System.out.println("-------------------------------------------------");
		System.out.println("Your password must be no less than 8 characters.");
		System.out.println("Your password must contain one number.");
		System.out.println("Your password must contain one letter.");
		System.out.println("-------------------------------------------------");
		
		while (true) {
			System.out.println("-------------------------");
			System.out.println("Enter your new password: ");
			System.out.println("-------------------------");
			newPassword = input.nextLine();
			
			if (!AccountValidator.validatePassword(newPassword)) {
				System.err.println("Invalid password. Try again.");
				continue;
			}
			
			System.out.println("---------------------------");
			System.out.println("Confirm your new password: ");
			System.out.println("---------------------------");
			String confirmPassword = input.nextLine();

			if (!newPassword.equals(confirmPassword)) {
				System.err.println("\nYour passwords do not match. Try again.\n");
				continue;
			} break;
		}

		boolean success;
		if (useSecurityAnswer) {
			success = AccountManager.changePassWithAns(username, credential, newPassword);
		} else {
			success = AccountManager.changePassWithCurr(username, credential, newPassword);
		}

		if (success) {
			System.out.println("\nPassword for user '" + username + "' updated successfully!\n");
		} else {
			System.err.println("\nPassword update failed. An unknown error occured.\n");
		}
	}

  /**
    * Handles the deletion of the currently logged in account.
	*
	* Prompts the user to confirm the deletion using {@link #isYes()}.
	* If the user confirms, then all the data associated with the account is deleted, and the user is then logged out.
	* If the user types n or no, no further changes are made.
	*
	* @see #isYes()
	* @see #handleLogout()
    * 
    * @author Apostolos Tsano
    */
	static void handleDeleteAccount() {
		System.out.println("This permanently deletes your account and all its data.");
	    System.out.println("Are you sure? (y/n)");
	    if (!isYes()) {
	        System.out.println("Account deletion cancelled.");
	        return;
	    }
		
	    System.out.println("Enter your password: ");
	    String password = input.nextLine();
	    String question = AccountManager.getSecurityQuestion();
	    System.out.println(question != null ? question : "Enter your security answer: ");
	    String answer = input.nextLine();
	
	    if (AccountManager.deleteUser(password, answer)) {
	        System.out.println("\nYour account has been deleted.\n");
	    } else {
	        System.err.println("\nDeletion failed: Incorrect password or security answer.\n");
	    }
	}
	
  /**
	* Handles the logging out of the current user.
	*  
	* Ends the current user session and clears any session data,
	* then it will take you back to the login screen.
    *
	* @see #handleExit()
	*
	* @author Apostolos Tsano
	*/
	static void handleLogout() {
		if (AccountManager.getCurrentUser() != null) {
			AccountManager.signOut();
			System.out.println("\nYou have logged out.\n");
		} else {
			System.err.println("\nNo one is logged in.\n");
		}
	}

  /**
	* Handles exiting the program.
	* 
	* Displays a closing message and terminates the application.
	*
    * @see #handleLogout()
	*
	* @author Apostolos Tsano
	*/
	static void handleExit() {
		if (AccountManager.getCurrentUser() != null) {
	        handleLogout();
	    }
		input.close();
	    System.out.println("Goodbye, hope to see you again soon!");
	    System.exit(0);
	}

  /**
	* Allows the user to make choices.
	* 
	* Yes or no prompting,
	*
	* @author Apostolos Tsano
	*/
	static boolean isYes() {
    while (true) {
        String response = input.nextLine().trim().toLowerCase();
        
        if (response.equals("y") || response.equals("yes")) {
        	return true;
        }
        if (response.equals("n") || response.equals("no")) {
        	return false;
        }
        System.err.println("\nPlease enter y or n: ");
    }
}
}
