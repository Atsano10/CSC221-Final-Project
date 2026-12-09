package accounts;

import validations.AccountValidator;
import storage.AccountStorage;
import storage.BudgetStorage;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Provides account management operations and authentication utilities.
 * 
 * @author Darren
 * @author Aarush
 * @author Ronnie
 * @author Vic
 */
public final class AccountManager {

	/**
	 * Defines whether authentication is checking a password or a security answer.
	 * 
	 * @author Vic
	 */
	public enum AuthType {

		// Verify identity using password
		PASSWORD,

		// Verify identity using security question answer
		SECURITY_ANSWER
	}

	// Username of signed in user. null when no one is signed in.
	private static String currentUser = null;

	// PBKDF2 configuration constants
	private static final String HASH_ALGORITHM = "PBKDF2WithHmacSHA256";
	private static final int HASH_ITERATIONS = 65536;
	private static final int KEY_LENGTH = 256;
	private static final int SALT_BYTES = 16;

	/**
	 * Private constructor that prevents creation of an AccountManager object.
	 * 
	 * @author Aarush
	 */
	private AccountManager() {

	}

	/**
	 * Registers a user, setting up their username, password, and security question
	 * and answer.
	 * 
	 * @param username The username the user wants to create.
	 * @param password The plaintext password for the account.
	 * @param question The security question the user chooses.
	 * @param answer   The plaintext answer to the security question.
	 * @return True if the user was successfully registered.
	 * 
	 * @author Vic
	 */
	public static boolean registerUser(String username, String password, String question, String answer) {

		// Validation loop from validation team.
		String valUsername = AccountValidator.validateString(username);
		String valPassword = AccountValidator.validateString(password);
		String valQuestion = AccountValidator.validateString(question);
		String valAnswer = AccountValidator.validateString(answer);

		String[] strParams = { valUsername, valPassword, valQuestion, valAnswer };
		for (String param : strParams) {
			if (param == null)
				return false;
		}

		if (!(AccountValidator.validateUserName(valUsername) && AccountValidator.validatePassword(valPassword)
				&& AccountValidator.validateQuestion(valQuestion) && AccountValidator.validateSecretAnswer(valAnswer)))
			return false;

		// Verifies that this username does not exist yet.
		if (verifyUsername(valUsername))
			return false;

		// Hashes the necessary text
		String hashedPassword = hashPlaintext(valPassword);
		String hashedAnswer = hashPlaintext(valAnswer.toLowerCase());

		// Creates user in persistent record, or fails and stops this operation.
		if (!AccountStorage.saveUser(valUsername, hashedPassword, valQuestion, hashedAnswer))
			return false;

		currentUser = valUsername;

		return true;
	}

	/**
	 * Removes the currently signed-in user account after verifying both their
	 * password and security answer.
	 * 
	 * @param password       The plaintext password to verify.
	 * @param securityAnswer The plaintext security answer to verify.
	 * @return True if the user account was successfully deleted.
	 * 
	 * @bug Delete User action was not consistent (PFM-133)
	 * 
	 * @author Vic
	 */
	public static boolean deleteUser(String password, String securityAnswer) {

		// Validates not null/empty.
		// Subject to change depending on integration team's decisions.
		String username = getCurrentUser();

		String valUsername = AccountValidator.validateString(username);
		String valPassword = AccountValidator.validateString(password);
		String valAnswer = AccountValidator.validateString(securityAnswer);

		String[] strParams = { valUsername, valPassword, valAnswer };

		for (String param : strParams) {
			if (param == null)
				return false;
		}
		valAnswer = valAnswer.toLowerCase();

		if (!(verifyIdentity(valUsername, valPassword, AuthType.PASSWORD)
				&& verifyIdentity(valUsername, valAnswer, AuthType.SECURITY_ANSWER)))
			return false;

		// Completes the consistent operation,
		// "rolling back" the deleted user info if the budget deletion fails.
		AccountStorage.StoredUser user = AccountStorage.getUserInfo(valUsername);
		if (user == null)
			return false;

		if (!AccountStorage.deleteUser(valUsername))
			return false;

		try {
			if (!BudgetStorage.deleteAllBudgets(valUsername)) {
				AccountStorage.saveUser(valUsername, user.hashedPassword(), user.question(), user.hashedAnswer());
				return false;
			}
		} catch (IOException e) {
			AccountStorage.saveUser(valUsername, user.hashedPassword(), user.question(), user.hashedAnswer());
			return false;
		}

		signOut();
		return true;
	}

	/**
	 * Signs in a user and starts their session if credentials match.
	 * 
	 * @param username The username of the account.
	 * @param password The plaintext password to verify.
	 * @return True if the user was successfully signed in.
	 * 
	 * @author Darren
	 */
	public static boolean signIn(String username, String password) {

		String validatedUser = AccountValidator.validateString(username);
		String validatedPass = AccountValidator.validateString(password);

		if (validatedUser == null || validatedPass == null) {
			return false;
		}

		if (!verifyIdentity(validatedUser, validatedPass, AuthType.PASSWORD)) {
			return false;
		}

		currentUser = validatedUser;

		return true;
	}

	/**
	 * Ends the current user session.
	 * 
	 * @author Darren
	 */
	public static void signOut() {
		currentUser = null;
	}

	/**
	 * Publicly allows password changes with the current password.
	 * 
	 * @param username    The username of the account.
	 * @param currentPass The plaintext password of the account.
	 * @param newPassword The new plaintext password to set.
	 * @return True if password is successfully changed.
	 * 
	 * @author Darren
	 */
	public static boolean changePassWithCurr(String username, String currentPass, String newPassword) {
		return changePassword(username, currentPass, newPassword, AuthType.PASSWORD);
	}

	/**
	 * Publicly allows password changes with the security answer.
	 * 
	 * @param username    The username of the account.
	 * @param answer      The plaintext security answer of the account.
	 * @param newPassword The new plaintext password to set.
	 * @return True if password is successfully changed.
	 * 
	 * @author Darren
	 */
	public static boolean changePassWithAns(String username, String answer, String newPassword) {
		return changePassword(username, answer, newPassword, AuthType.SECURITY_ANSWER);
	}

	/**
	 * Internally changes a user's password after verifying their authentication
	 * type.
	 * 
	 * @param username    The username of the account.
	 * @param credential  The plaintext security answer or password to verify
	 *                    identity.
	 * @param newPassword The new plaintext password to set.
	 * @param authType    The type of authentication being used.
	 * @return True if the password was successfully changed.
	 * 
	 * @bug Password was not able to be changed with all credential types (PFM-160)
	 * 
	 * @author Darren
	 */
	private static boolean changePassword(String username, String credential, String newPassword, AuthType authType) {

		String validatedUser = AccountValidator.validateString(username);
		String validatedCred = AccountValidator.validateString(credential);
		String validatedPass = AccountValidator.validateString(newPassword);

		if (validatedUser == null || validatedCred == null || validatedPass == null) {
			return false;
		}

		if (authType == AuthType.SECURITY_ANSWER) {
			validatedCred = validatedCred.toLowerCase();
		}

		if (!AccountValidator.validatePassword(validatedPass)) {
			return false;
		}

		if (!verifyIdentity(validatedUser, validatedCred, authType)) {
			return false;
		}

		String hashedPass = hashPlaintext(validatedPass);

		return AccountStorage.updatePassword(validatedUser, hashedPass);
	}

	/**
	 * Verifies a user's identity through their username and security answer
	 * specifically.
	 * 
	 * @param username The username of the account.
	 * @param answer The plaintext security answer to verify identity.
	 * @return True if the credentials for this username match.
	 * 
	 * @author Vic
	 */
	public static boolean verifySecurity(String username, String answer) {
		String validatedUser = AccountValidator.validateString(username);
		String validatedAns = AccountValidator.validateString(answer);

		if (validatedUser == null || validatedAns == null) {
			return false;
		}

		validatedAns = validatedAns.toLowerCase();

		return verifyIdentity(validatedUser, validatedAns, AuthType.SECURITY_ANSWER);
	}

	/**
	 * Updates the security question and answer for the signed-in user after
	 * verifying their password.
	 * 
	 * @param password    The plaintext password to verify identity.
	 * @param newQuestion The new security question to set.
	 * @param newAnswer   The new plaintext security answer to set.
	 * @return True if the security setup was successfully updated.
	 * 
	 * @author Darren
	 */
	public static boolean changeSecuritySetup(String password, String newQuestion, String newAnswer) {
		String username = getCurrentUser();

		if (username == null || newQuestion == null) {
			return false;
		}

		String validatedPass = AccountValidator.validateString(password);
		String validatedAnswer = AccountValidator.validateString(newAnswer);

		if (validatedPass == null || validatedAnswer == null) {
			return false;
		}
		validatedAnswer = validatedAnswer.toLowerCase();

		if (!AccountValidator.validateSecretAnswer(validatedAnswer)) {
			return false;
		}

		if (!AccountValidator.validateQuestion(newQuestion)) {
			return false;
		}

		if (!verifyIdentity(username, validatedPass, AuthType.PASSWORD)) {
			return false;
		}

		String hashedAnswer = hashPlaintext(validatedAnswer);

		return AccountStorage.updateQuestionAndAnswer(username, newQuestion, hashedAnswer);
	}

	/**
	 * Returns the security question for the currently signed-in user.
	 * 
	 * @return The security question, or null if no user is signed in.
	 * 
	 * @author Ronnie
	 */
	public static String getSecurityQuestion() {
		String username = getCurrentUser();

		if (username == null) {
			return null;
		}
		/*
		 * The current issue with this is that we don't have a way to take out
		 * specifically the security question instead of say the hashed password, so it
		 * will depend on how Storage implements.
		 */
		AccountStorage.StoredUser user = AccountStorage.getUserInfo(username);

		if (user == null) {
			return null;
		}

		return user.question();
	}

	/**
	 * Returns the username of the currently signed-in user.
	 * 
	 * @return The username of the active session, or null if no user is signed in.
	 * 
	 * @author Ronnie
	 */
	public static String getCurrentUser() {
		String username = currentUser;

		// Checks to make sure a username is in the current system
		if (!verifyUsername(username)) {
			return null;
		}
		return username;
	}

	/**
	 * Hashes a plaintext password or answer using the PBKDF2 algorithm with a
	 * random salt.
	 * 
	 * @param plaintext The plaintext string to hash.
	 * @return The salted hash string, or null if input is invalid.
	 * 
	 * @author Aarush
	 * @author Vic
	 */
	static String hashPlaintext(String plaintext) {
		// Checks that the plaintext argument is not null or empty.
		if (plaintext == null || plaintext.isEmpty()) {
			return null;
		}

		try {
			// Generates a cryptographically secure random salt.
			SecureRandom random = new SecureRandom();
			byte[] salt = new byte[SALT_BYTES];
			random.nextBytes(salt);

			// Hashes the plaintext with PBKDF2 using the salt.
			KeySpec spec = new PBEKeySpec(plaintext.toCharArray(), salt, HASH_ITERATIONS, KEY_LENGTH);
			SecretKeyFactory factory = SecretKeyFactory.getInstance(HASH_ALGORITHM);
			byte[] hash = factory.generateSecret(spec).getEncoded();

			// Combines salt and hash into a string separated by a colon.
			return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
		} catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
			return null;
		}
	}

	/**
	 * Checks if a plaintext string matches a stored PBKDF2 hash using constant-time
	 * comparison.
	 * 
	 * @param plaintext  The plaintext string to check.
	 * @param storedHash The stored hash to compare against.
	 * @return True if the plaintext matches the stored hash, false otherwise.
	 * 
	 * @author Aarush
	 * @author Vic
	 */
	static boolean comparePlaintextToHash(String plaintext, String storedHash) {
		// Checks that the arguments are not null or empty.
		if (plaintext == null || storedHash == null || plaintext.isEmpty() || storedHash.isEmpty()) {
			return false;
		}

		// Checks if both the salt and hash actually exist
		String[] parts = storedHash.split(":");
		if (parts.length != 2) {
			return false;
		}

		try {
			// Decodes the stored salt and hash from Base64.
			byte[] salt = Base64.getDecoder().decode(parts[0]);
			byte[] expectedHash = Base64.getDecoder().decode(parts[1]);

			// Hashes the input plaintext using the stored salt to verify against expected
			// hash.
			KeySpec spec = new PBEKeySpec(plaintext.toCharArray(), salt, HASH_ITERATIONS, expectedHash.length * 8);
			SecretKeyFactory factory = SecretKeyFactory.getInstance(HASH_ALGORITHM);
			byte[] candidateHash = factory.generateSecret(spec).getEncoded();

			// Compares the generated hash with the stored hash using constant-time
			// comparison.
			return MessageDigest.isEqual(candidateHash, expectedHash);
		} catch (IllegalArgumentException | NoSuchAlgorithmException | InvalidKeySpecException e) {
			return false;
		}
	}

	/**
	 * Checks if a username exists in storage.
	 * 
	 * @param username The username to check.
	 * @return True if the username exists in storage, false otherwise.
	 * 
	 * @author Aarush
	 */
	static boolean verifyUsername(String username) {
		if (username == null) {
			return false;
		}

		String trimmedUsername = username.trim();
		if (trimmedUsername.isEmpty()) {
			return false;
		}

		return AccountStorage.findUser(trimmedUsername);
	}

	/**
	 * Verifies a user's identity by checking their password or security answer
	 * against storage.
	 * 
	 * @param username  The username to check.
	 * @param plaintext The plaintext password or security answer.
	 * @param authType  The type of credential being checked.
	 * @return True if the credentials match, false otherwise.
	 * 
	 * @author Aarush
	 */
	static boolean verifyIdentity(String username, String plaintext, AuthType authType) {
		if (username == null || plaintext == null || authType == null) {
			return false;
		}

		if (!verifyUsername(username)) {
			return false;
		}

		// Calls storage stub to access the stored hash for this user.
		AccountStorage.StoredUser user = AccountStorage.getUserInfo(username);
		if (user == null) {
			return false;
		}

		String storedHash;
		if (authType == AuthType.PASSWORD) {
			storedHash = user.hashedPassword();
		} else {
			storedHash = user.hashedAnswer();
		}

		if (storedHash == null) {
			return false;
		}
		return comparePlaintextToHash(plaintext, storedHash);
	}
}
