package auth.service;

import auth.model.AuthResult;
import auth.repository.UserRepository;
import internal.models.schemas.User;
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
    public AuthResult register(String userId, String username, String password, String email, 
                               String phoneNumber, String fullName, String userType) {
        // Validate input
        if (userId == null || userId.trim().isEmpty()) {
            return new AuthResult(false, "User ID cannot be empty");
        }
        if (username == null || username.trim().isEmpty()) {
            return new AuthResult(false, "Username cannot be empty");
        }
        if (password == null || password.trim().isEmpty()) {
            return new AuthResult(false, "Password cannot be empty");
        }
        if (email == null || email.trim().isEmpty()) {
            return new AuthResult(false, "Email cannot be empty");
        }

        // Check if user already exists by username
        User existingUser = userRepository.findByUsername(username);
        if (existingUser != null) {
            return new AuthResult(false, "Username already exists");
        }

        // Check if userId already exists (ensure unique user_id)
        User existingUserById = userRepository.findById(userId);
        if (existingUserById != null) {
            return new AuthResult(false, "User ID already exists");
        }

        // Create new user with all profile details
        User newUser = new User(userId, username, email, phoneNumber, fullName, userType);
        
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

