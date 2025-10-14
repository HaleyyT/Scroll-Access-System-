package auth.service;

import auth.model.AuthResult;

/**
 * Service interface for authentication operations
 * This is the main API that other CLI modules should use
 */
public interface AuthService {
    /**
     * Registers a new user with the given username and password
     * @param username The desired username
     * @param password The password
     * @return AuthResult containing success status, message, and user data if successful
     */
    AuthResult register(String username, String password);

    /**
     * Logs in a user with the given username and password
     * @param username The username
     * @param password The password
     * @return AuthResult containing success status, message, and user data if successful
     */
    AuthResult login(String username, String password);
}

