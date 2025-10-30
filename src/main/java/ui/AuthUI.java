package ui;

import java.awt.GraphicsEnvironment;
import java.io.Console;
import java.util.Arrays;
import java.util.Scanner;

import javax.swing.JOptionPane;
import javax.swing.JPasswordField;

import org.json.JSONObject;

import auth.model.AuthResult;
import auth.service.AuthService;
import auth.service.AuthServiceImpl;
import internal.models.Database;
import internal.models.Schema;
import internal.models.schemas.User;
import internal.query.Request;
import internal.query.Response;

/**
 * Authentication UI for login and registration
 * Handles user authentication flow and transitions to main UI
 */
public class AuthUI {
    private final Database db;
    private final AuthService authService;
    private final Scanner scanner;
    private User currentUser;
    // Default admin credentials (seeded silently on startup if missing)
    private static final String DEFAULT_ADMIN_USERNAME = "admin";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin123";
    private static final String DEFAULT_ADMIN_EMAIL = "admin@example.com";
    private static final String DEFAULT_ADMIN_PHONE = "+61 412 345 678";
    private static final String DEFAULT_ADMIN_FULLNAME = "System Administrator";

    public AuthUI() {
        // Initialize database
        this.db = Database.getInstance();
        
        this.authService = new AuthServiceImpl();
        this.scanner = new Scanner(System.in);
        this.currentUser = null;

        // Ensure a default admin exists without printing to stdout
        ensureDefaultAdmin();
    }

    /**
     * Main entry point for the authentication UI
     * Displays welcome screen and handles login/register flow
     */
    public void start() {
        System.out.println("==========================================");
        System.out.println("  Virtual Scroll Access System (VSAS)");
        System.out.println("==========================================");
        System.out.println();

        boolean running = true;
        while (running) {
            if (currentUser == null) {
                // User not logged in - show auth menu
                displayAuthMenu();
                int choice = getMenuChoice(1, 3);

                switch (choice) {
                    case 1 -> handleLogin();
                    case 2 -> handleRegister();
                    case 3 -> {
                        System.out.println("\nThank you for using VSAS. Goodbye!");
                        running = false;
                    }
                }
            } else {
                // User logged in - show main UI
                MainUI mainUI = new MainUI(currentUser, this);
                mainUI.display();
                
                // After logout, clear current user
                currentUser = null;
            }
        }

        //scanner.close();
    }

    private void ensureDefaultAdmin() {
        try {
            auth.repository.UserRepository ur = new auth.repository.UserRepository();
            auth.repository.PasswordRepository pr = new auth.repository.PasswordRepository();
            internal.models.schemas.User existing = ur.findByUsername(DEFAULT_ADMIN_USERNAME);
            if (existing == null) {
                String adminId = ur.generateUserId();
                internal.models.schemas.User admin = new internal.models.schemas.User(
                    adminId,
                    DEFAULT_ADMIN_USERNAME,
                    DEFAULT_ADMIN_EMAIL,
                    DEFAULT_ADMIN_PHONE,
                    DEFAULT_ADMIN_FULLNAME,
                    "admin"
                );
                boolean ok = ur.saveUser(admin);
                if (ok) {
                    pr.savePassword(adminId, DEFAULT_ADMIN_PASSWORD);
                }
            }
        } catch (Exception ignored) {
            // Silent: do not block UI if seeding fails
        }
    }

    /**
     * Display authentication menu options
     */
    private void displayAuthMenu() {
        System.out.println("\n--------------------------");
        System.out.println("|   Welcome to VSAS      |");
        System.out.println("--------------------------");
        System.out.println("1. Login");
        System.out.println("2. Register");
        System.out.println("3. Exit");
        System.out.print("\nPlease select an option: ");
    }

    /**
     * Handle user login
     */
    private void handleLogin() {
        System.out.println("\n==========================================");
        System.out.println("              Login");
        System.out.println("==========================================");

        System.out.print("Username: ");
        String username = scanner.nextLine().trim();

        System.out.print("Password: ");
        String password = readPassword();

        // Attempt login
        AuthResult result = authService.login(username, password);

        if (result.isSuccess()) {
            currentUser = result.getUser();
            System.out.println("\n✓ " + result.getMessage());
            System.out.println("Welcome, " + currentUser.getFullName() + "!");
        } else {
            System.out.println("\n✗ " + result.getMessage());
            System.out.println("Please try again.");
        }
    }

    /**
     * Handle user registration
     */
    private void handleRegister() {
        System.out.println("\n==========================================");
        System.out.println("           Registration");
        System.out.println("==========================================");

        // Ask if user wants a custom ID
        System.out.print("Would you like to set a custom User ID? [y/N]: ");
        String customiseIDChoice = scanner.nextLine().trim().toLowerCase();
        String userId;

        if (customiseIDChoice.equals("y") || customiseIDChoice.equals("yes")) {
            // User wants a custom ID
            System.out.print("Enter custom User ID: ");
            userId = scanner.nextLine().trim();
            
            if (userId.isEmpty()) {
                System.out.println("\n✗ User ID cannot be empty.");
                System.out.println("Please try again.");
                return;
            }
            
            // Immediately validate that the custom ID is not already taken
            Request checkRequest = new Request(Schema.USERS.tableName());
            Response checkResponse = db.read(checkRequest);
            
            if (checkResponse.isSuccess() && checkResponse.getData() instanceof JSONObject) {
                JSONObject allUsers = (JSONObject) checkResponse.getData();
                if (allUsers.has(userId)) {
                    System.out.println("\n✗ User ID '" + userId + "' is already taken.");
                    System.out.println("Please try again with a different ID.");
                    return;
                }
            } else {
                System.out.println("\n✗ Error checking user ID: " + checkResponse.getMessage());
                System.out.println("Please try again.");
                return;
            }
            
            System.out.println("✓ User ID '" + userId + "' is available.");
        } else {
            // Auto-generate ID by finding the largest integer ID and incrementing
            Request request = new Request(Schema.USERS.tableName());
            Response response = db.read(request);
            
            if (response.isSuccess() && response.getData() instanceof JSONObject) {
                JSONObject allUsers = (JSONObject) response.getData();
                int maxId = 0;
                
                // Find the largest numeric ID
                for (String key : allUsers.keySet()) {
                    try {
                        int numericId = Integer.parseInt(key);
                        if (numericId > maxId) {
                            maxId = numericId;
                        }
                    } catch (NumberFormatException e) {
                        // Skip non-numeric IDs
                    }
                }
                
                // Increment to get the next ID
                userId = String.valueOf(maxId + 1);
                System.out.println("Auto-generated User ID: " + userId);
            } else {
                System.out.println("\n✗ Error reading user data: " + response.getMessage());
                System.out.println("Please try again.");
                return;
            }
        }

        System.out.print("Username: ");
        String username = scanner.nextLine().trim();

        // Immediately check if username already exists
        auth.repository.UserRepository ur = new auth.repository.UserRepository();
        if (ur.findByUsername(username) != null) {
            System.out.println("\n✗ Username already exists");
            System.out.println("Please try again with a different username.");
            return;
        }

        System.out.print("Password: ");
        String password = readPassword();
        while (password.length() < 8) {
            System.out.print("Password must be at least 8 characters long. Please enter a password: ");
            password = readPassword();
        }

        // Email with validation
        String email;
        while (true) {
            System.out.print("Email: ");
            email = scanner.nextLine().trim();
            if (isValidEmail(email)) {
                break;
            } else {
                System.out.println("✗ Invalid email format. Please enter a valid email address.");
            }
        }

        // Phone number with validation
        String phoneNumber;
        while (true) {
            System.out.print("Phone Number (Australian format): ");
            phoneNumber = scanner.nextLine().trim();
            if (isValidAustralianPhone(phoneNumber)) {
                break;
            } else {
                System.out.println("✗ Invalid Australian phone number. Please use format: 04XX XXX XXX or +61 4XX XXX XXX");
            }
        }

        System.out.print("Full Name: ");
        String fullName = scanner.nextLine().trim();

        // Default user type is "user" (not admin)
        String userType = "user";

        // Attempt registration
        AuthResult result = authService.register(userId, username, password, email, 
                                                 phoneNumber, fullName, userType);

        if (result.isSuccess()) {
            System.out.println("\n✓ " + result.getMessage());
            System.out.println("You can now login with your credentials.");
        } else {
            System.out.println("\n✗ " + result.getMessage());
            System.out.println("Please try again.");
        }
    }

    /**
     * Get menu choice from user with validation
     * 
     * @param min minimum valid option
     * @param max maximum valid option
     * @return validated menu choice
     */
    private int getMenuChoice(int min, int max) {
        while (true) {
            try {
                String input = scanner.nextLine().trim();
                int choice = Integer.parseInt(input);
                if (choice >= min && choice <= max) {
                    return choice;
                }
                System.out.print("Invalid choice. Please enter a number between " + min + " and " + max + ": ");
            } catch (NumberFormatException e) {
                System.out.print("Invalid input. Please enter a number: ");
            }
        }
    }

    /**
     * Set current user (used for logout)
     */
    public void logout() {
        currentUser = null;
    }

    /**
     * Validate email format
     * Checks for basic email pattern: username@domain.extension
     * 
     * @param email the email address to validate
     * @return true if email format is valid, false otherwise
     */
    private boolean isValidEmail(String email) {
        if (email == null || email.isEmpty()) {
            return false;
        }
        // Simple email regex pattern
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        return email.matches(emailRegex);
    }

    /**
     * Validate Australian phone number format
     * Accepts the following formats:
     * - Mobile: 04XX XXX XXX (10 digits starting with 04)
     * - Mobile with country code: +61 4XX XXX XXX
     * - Allows spaces, hyphens, and parentheses
     * 
     * @param phoneNumber the phone number to validate
     * @return true if phone number is valid Australian format, false otherwise
     */
    private boolean isValidAustralianPhone(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            return false;
        }
        
        // Remove common formatting characters
        String cleaned = phoneNumber.replaceAll("[\\s\\-()]", "");
        
        // Check for Australian mobile numbers
        // Format 1: 04XX XXX XXX (10 digits starting with 04)
        if (cleaned.matches("^04\\d{8}$")) {
            return true;
        }
        
        // Format 2: +614XX XXX XXX (country code +61 followed by mobile without leading 0)
        if (cleaned.matches("^\\+614\\d{8}$")) {
            return true;
        }
        
        // Format 3: 614XX XXX XXX (country code 61 followed by mobile without leading 0)
        if (cleaned.matches("^614\\d{8}$")) {
            return true;
        }
        
        // Format 4: Australian landline numbers (02, 03, 07, 08 area codes)
        if (cleaned.matches("^0[2378]\\d{8}$")) {
            return true;
        }
        
        // Format 5: Landline with country code
        if (cleaned.matches("^\\+61[2378]\\d{8}$")) {
            return true;
        }
        
        return false;
    }

    /**
     * Read password with masking (hidden input)
     * Uses Console.readPassword() if available, falls back to Scanner if not
     * 
     * @return the password as a String
     */
    private String readPassword() {
        Console console = System.console();
        if (console != null) {
            // Console available - use readPassword for hidden input
            char[] passwordChars = console.readPassword();
            return new String(passwordChars);
        }

        // No console (e.g., running inside IDE).
        // Avoid Swing when tests inject System.in (ByteArrayInputStream) to prevent blocking.
        boolean injectedInput = System.in instanceof java.io.ByteArrayInputStream;
        if (!GraphicsEnvironment.isHeadless() && !injectedInput) {
            JPasswordField passwordField = new JPasswordField();
            int result = JOptionPane.showConfirmDialog(
                null,
                passwordField,
                "Password:",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
            );
            if (result == JOptionPane.OK_OPTION) {
                char[] pwd = passwordField.getPassword();
                String out = new String(pwd);
                Arrays.fill(pwd, '\0');
                return out;
            } else {
                // Treat cancel as empty input so callers can handle validation
                return "";
            }
        }

        // Headless fallback (e.g., tests/CI): visible input
        return scanner.nextLine();
    }
}

