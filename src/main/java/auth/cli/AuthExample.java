package auth.cli;

import auth.model.AuthResult;
import auth.service.AuthService;
import auth.service.AuthServiceImpl;
import internal.models.Database;
import internal.models.schemas.User;

/**
 * Example demonstrating how to use the AuthService API
 * This shows how other CLI modules can integrate authentication
 */
public class AuthExample {
    
    public static void main(String[] args) {
        // Initialize database (creates database directory and files if needed)
        Database.getInstance();
        
        // Create auth service instance
        AuthService authService = new AuthServiceImpl();
        
        System.out.println("=== Authentication API Example ===\n");
        
        // Example 1: Register a new user
        System.out.println("1. Registering a new user...");
        AuthResult registerResult = authService.register("USER001", "demo_user", "demo123", 
                                                         "demo@example.com", "1234567890", 
                                                         "Demo User", "customer");
        
        if (registerResult.isSuccess()) {
            System.out.println("✓ " + registerResult.getMessage());
            User newUser = registerResult.getUser();
            System.out.println("  User ID: " + newUser.getUserId());
            System.out.println("  Username: " + newUser.getUsername());
            System.out.println("  Email: " + newUser.getEmail());
            System.out.println("  Phone: " + newUser.getPhoneNumber());
            System.out.println("  Full Name: " + newUser.getFullName());
            System.out.println("  User Type: " + newUser.getUserType());
        } else {
            System.out.println("✗ " + registerResult.getMessage());
        }
        
        System.out.println();
        
        // Example 2: Try to register with same username (should fail)
        System.out.println("2. Trying to register duplicate username...");
        AuthResult duplicateResult = authService.register("USER002", "demo_user", "different_password",
                                                          "other@example.com", "9876543210",
                                                          "Other User", "customer");
        
        if (duplicateResult.isSuccess()) {
            System.out.println("✓ " + duplicateResult.getMessage());
        } else {
            System.out.println("✗ " + duplicateResult.getMessage() + " (Expected)");
        }
        
        System.out.println();
        
        // Example 3: Login with correct credentials
        System.out.println("3. Logging in with correct credentials...");
        AuthResult loginResult = authService.login("demo_user", "demo123");
        
        if (loginResult.isSuccess()) {
            System.out.println("✓ " + loginResult.getMessage());
            User loggedInUser = loginResult.getUser();
            System.out.println("  User ID: " + loggedInUser.getUserId());
            System.out.println("  Username: " + loggedInUser.getUsername());
        } else {
            System.out.println("✗ " + loginResult.getMessage());
        }
        
        System.out.println();
        
        // Example 4: Login with wrong password
        System.out.println("4. Logging in with wrong password...");
        AuthResult wrongPasswordResult = authService.login("demo_user", "wrong_password");
        
        if (wrongPasswordResult.isSuccess()) {
            System.out.println("✓ " + wrongPasswordResult.getMessage());
        } else {
            System.out.println("✗ " + wrongPasswordResult.getMessage() + " (Expected)");
        }
        
        System.out.println();
        
        // Example 5: Login with non-existent user
        System.out.println("5. Logging in with non-existent user...");
        AuthResult nonExistentResult = authService.login("unknown_user", "password");
        
        if (nonExistentResult.isSuccess()) {
            System.out.println("✓ " + nonExistentResult.getMessage());
        } else {
            System.out.println("✗ " + nonExistentResult.getMessage() + " (Expected)");
        }
        
        System.out.println();
        
        // Example 6: How to use in your CLI module
        System.out.println("6. Example integration pattern:");
        System.out.println("   // Registration:");
        System.out.println("   AuthResult result = authService.register(userId, username, password,");
        System.out.println("                                            email, phone, fullName, userType);");
        System.out.println("   // Login:");
        System.out.println("   AuthResult result = authService.login(username, password);");
        System.out.println("   if (result.isSuccess()) {");
        System.out.println("       User currentUser = result.getUser();");
        System.out.println("       String userId = currentUser.getUserId();");
        System.out.println("       String email = currentUser.getEmail();");
        System.out.println("       // Use user information for your operations");
        System.out.println("   }");
        
        System.out.println("\n=== Example Complete ===");
    }
}

