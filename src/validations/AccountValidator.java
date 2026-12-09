package validations;

/**
 * Provides validation utilities for user account information entered during
 * registration and account management.
 *
 * @author Mohammed Islam
 * @author Julio
 */
public final class AccountValidator {

	//Minimum username length
	private static final int MIN_USERNAME_LEN = 3;

	//Maximum username length
	private static  final int MAX_USERNAME_LEN = 20;

	//Minimum password length
	private static final int MIN_PASSWORD_LEN = 8;

	//Minimum security answer length
	private static final int MIN_ANSWER_LEN = 2;
	
	//Minimum security question length
	private static final int MIN_QUESTION_LEN = 5;

	/**
	 * Private constructor that prevents creation of an AccountValidator object.
	 *
	 * @author Mohammed Islam
	 */
	private AccountValidator() {

	}
	/**
 	 * Checks whether a username is a reserved Windows device name.
 	 *
 	 * @param userName The username to check.
 	 * @return True if the username is reserved, otherwise false.
 	 *
 	 * @author Mohammed Islam
 	 */
	private static boolean isReservedWindowsName(String userName) {

    String[] reservedNames = {
        "CON", "PRN", "AUX", "NUL",
        "COM1", "COM2", "COM3", "COM4", "COM5",
        "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5",
        "LPT6", "LPT7", "LPT8", "LPT9"
    };

    for (String name : reservedNames) {
        if (userName.equalsIgnoreCase(name)) {
            return true;
        }
    }

    return false;
}

	/**
	 * Checks whether a username meets the application's requirements.
 	 * A username must contain 3 to 20 characters.
     * Only letters, numbers, and underscores are allowed.
     * Leading and trailing whitespace is ignored during validation.
     *
 	 * @param userName The username entered by the user.
 	 * @return True if the username is valid, otherwise false.
 	 * Returns false if the username is null.
	 *
	 * @bug Registration accepted reserved Windows device names such as nul, and
     * the first upload then crashed with NoSuchFileException (PFM-175).
	 * 
	 * @author Mohammed Islam
	 */
	public static boolean validateUserName(String userName) {

		if (userName == null){
			return false;
		}

		userName = userName.trim();
		

		if (userName.length()<MIN_USERNAME_LEN || userName.length()>MAX_USERNAME_LEN){
			return false;
		}

		if (isReservedWindowsName(userName)) {
    		return false;
		}

		for (int i = 0; i < userName.length(); i++) {
            char character = userName.charAt(i);

            if (!Character.isLetterOrDigit(character)
                    && character != '_') {
                return false;
            }
        }


		return true;
	}

	/**
	 * Checks whether a password meets the application's requirements.
 	 * A password must contain at least 8 characters, one letter, and one number.
 	 * Special characters and whitespace are allowed.
 	 * Leading and trailing whitespace is ignored. Interior whitespace counts toward the minimum length.
  	 *
 	 * @param password The password entered by the user.
 	 * @return True if the password is valid, otherwise false.
 	 * Returns false if the password is null.
	 *
	 * @bug Passwords padded with surrounding whitespace passed validation and caused registration to fail (PFM-192).
	 *
	 * @author Mohammed Islam
	 */
	public static boolean validatePassword(String password) {
		if (password == null) {
            return false;
        }

		password = password.trim();
		if (password.length() < MIN_PASSWORD_LEN) {
			return false;
		}
		
        boolean hasLetter = false;
        boolean hasNumber = false;

        for (int i = 0; i < password.length(); i++) {
            char character = password.charAt(i);

            if (Character.isLetter(character)) {
                hasLetter = true;
            }

            if (Character.isDigit(character)) {
                hasNumber = true;
            }
        }

        return hasLetter && hasNumber;
	}

	/**
	 * Checks whether the secret answer meets the application's requirements.
 	 * The answer must contain at least 2 characters after trimming whitespace.
 	 *
 	 * @param secretAnswer The secret answer entered by the user.
 	 * @return True if the secret answer is valid, otherwise false.
 	 * Returns false if the answer is null.
	 
	 * @author Mohammed Islam
	 */
	public static boolean validateSecretAnswer(String secretAnswer) {
		if (secretAnswer == null) {
            return false;
        }

        return secretAnswer.trim().length() >= MIN_ANSWER_LEN;

	}
	
	/**
	 * Checks whether the secret question meets the application's requirements.
 	 * The question must contain at least 5 characters after trimming whitespace.
 	 *
 	 * @param question The secret question entered by the user.
 	 * @return True if the secret question is valid, otherwise false.
 	 * Returns false if the question is null.
	 * 
	 * @author Julio
	 */
	public static boolean validateQuestion(String question) {
		if (question == null) {
			return false;
		}

		return question.trim().length() >= MIN_QUESTION_LEN;
	}


	/**
	 * Checks and sanitizes a general string input by removing leading and
 	 * trailing whitespace.
 	 *
 	 * @param input The string entered by the user.
 	 * @return The trimmed string, or null if the input is null, empty, or
 	 * contains only whitespace
	 * @author Mohammed Islam
	 */
	public static String validateString(String input) {

		if (input == null || input.trim().isEmpty()) {
			return null;
		}

		return input.trim();
	}
}
