package auth.service;

import auth.model.AuthResult;

/**
 * Service interface for authentication operations
 * This is the main API that other CLI modules should use
 */
public interface AuthService {
    /**
     * Registers a new user with the given username and password
     * 
     * @param username The desired username
     * @param password The password
     * @return AuthResult with the following cases:
     *         Success: AuthResult(true, "Registration successful", User)
     *             - user field contains the newly created User object with userId and username
     *         Empty/null username: AuthResult(false, "Username cannot be empty", null)
     *             - occurs when username is null or contains only whitespace
     *         Empty/null password: AuthResult(false, "Password cannot be empty", null)
     *             - occurs when password is null or contains only whitespace
     *         Username exists: AuthResult(false, "Username already exists", null)
     *             - occurs when the username is already registered in the system
     *         Save failure: AuthResult(false, "Failed to register user", null)
     *             - occurs when the user creation process fails at the repository level
     */
    AuthResult register(String username, String password);

    /**
     * Logs in a user with the given username and password
     * 
     * @param username The username
     * @param password The password
     * @return AuthResult with the following cases:
     *         Success: AuthResult(true, "Login successful", User)
     *             - user field contains the authenticated User object with userId and username
     *         Empty/null username: AuthResult(false, "Username cannot be empty", null)
     *             - occurs when username is null or contains only whitespace
     *         Empty/null password: AuthResult(false, "Password cannot be empty", null)
     *             - occurs when password is null or contains only whitespace
     *         Invalid credentials: AuthResult(false, "Invalid username or password", null)
     *             - occurs when the username does not exist or the password is incorrect
     *             - note: the same message is used for both cases for security reasons
     */
    AuthResult login(String username, String password);
}

