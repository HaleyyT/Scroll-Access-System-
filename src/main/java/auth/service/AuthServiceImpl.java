package auth.service;

import auth.model.AuthResult;
import auth.model.User;
import auth.repository.UserRepository;
import auth.repository.PasswordRepository;

/**
 * Implementation of AuthService
 * Coordinates between UserRepository and PasswordRepository
 */
public class AuthServiceImpl implements AuthService {
    private UserRepository userRepository;
    private PasswordRepository passwordRepository;

    public AuthServiceImpl() {
        this.userRepository = new UserRepository();
        this.passwordRepository = new PasswordRepository();
    }

    @Override
    public AuthResult register(String username, String password) {
        // Validate input
        if (username == null || username.trim().isEmpty()) {
            return new AuthResult(false, "Username cannot be empty");
        }
        if (password == null || password.trim().isEmpty()) {
            return new AuthResult(false, "Password cannot be empty");
        }

        // Check if user already exists
        User existingUser = userRepository.findByUsername(username);
        if (existingUser != null) {
            return new AuthResult(false, "Username already exists");
        }

        // Create new user
        String userId = userRepository.generateUserId();
        User newUser = new User(userId, username);
        
        // Save user and password
        boolean userSaved = userRepository.saveUser(newUser);
        if (!userSaved) {
            return new AuthResult(false, "Failed to register user");
        }
        
        passwordRepository.savePassword(userId, password);
        
        return new AuthResult(true, "Registration successful", newUser);
    }

    @Override
    public AuthResult login(String username, String password) {
        // Validate input
        if (username == null || username.trim().isEmpty()) {
            return new AuthResult(false, "Username cannot be empty");
        }
        if (password == null || password.trim().isEmpty()) {
            return new AuthResult(false, "Password cannot be empty");
        }

        // Find user
        User user = userRepository.findByUsername(username);
        if (user == null) {
            return new AuthResult(false, "Invalid username or password");
        }

        // Check password
        boolean passwordMatches = passwordRepository.checkPassword(user.getUserId(), password);
        if (!passwordMatches) {
            return new AuthResult(false, "Invalid username or password");
        }

        return new AuthResult(true, "Login successful", user);
    }
}

