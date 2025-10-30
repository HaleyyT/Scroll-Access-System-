package ui;

import java.util.Scanner;
import org.json.JSONObject;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import org.json.JSONTokener;

import internal.models.schemas.User;
import internal.models.Schema;
import auth.repository.UserRepository;
import auth.repository.PasswordRepository;

/**
 * Main UI displayed after successful login
 * Shows user information and provides access to system features
 * 
 * Designed to be easily extended by other developers:
 * - Add new menu options by updating displayMenu() and handleMenuChoice()
 * - User information is available via the currentUser field
 * - Scanner is available for input handling
 */
public class MainUI {
    private final User currentUser;
    private final AuthUI authUI;
    private final Scanner scanner;

    public MainUI(User currentUser, AuthUI authUI) {
        this.currentUser = currentUser;
        this.authUI = authUI;
        this.scanner = new Scanner(System.in);
    }

    /**
     * Display the main UI
     * Shows user name and type at all times (as per requirements)
     */
    public void display() {
        boolean running = true;

        while (running) {
            displayHeader();
            displayMenu();

            int max = isAdmin() ? 3 : 2;
            int choice = getMenuChoice(1, max);

            switch (choice) {
                case 1 -> handleViewProfile();
                case 2 -> { handleLogout(); running = false; }
                case 3 -> { if (isAdmin()) handleAdminPanel(); }
            }
        }
    }

    /**
     * Display header with user name and type
     * This is shown at all times as per requirements
     */
    private void displayHeader() {
        System.out.println("\n==========================================");
        System.out.println("  Virtual Scroll Access System (VSAS)");
        System.out.println("==========================================");
        System.out.println("------------------------------------------");
        System.out.printf("| User: %-32s |%n", currentUser.getFullName());
        System.out.printf("| Type: %-32s |%n", currentUser.getUserType().toUpperCase());
        System.out.println("------------------------------------------");
    }

    /**
     * Display main menu options
     * 
     * TO EXTEND: Add new menu items here and handle them in handleMenuChoice()
     * Future developers can add:
     * - Scroll browsing (case 3)
     * - Upload scroll (case 4)
     * - Download scroll (case 5)
     * - Admin features (if user.getUserType().equals("admin"))
     * etc.
     */
    private void displayMenu() {
        System.out.println("\n--------------------------");
        System.out.println("|     Main Menu          |");
        System.out.println("--------------------------");
        System.out.println("1. View Profile");
        System.out.println("2. Logout");

        
        // TODO: Future menu items to be added here
        // System.out.println("3. Browse Scrolls");
        // System.out.println("4. Upload Scroll");
        // System.out.println("5. Download Scroll");

        // }
        
        if (isAdmin()) {
            System.out.println("3. Admin Panel");
        }
        System.out.print("\nPlease select an option: ");
    }

    /**
     * Handle viewing user profile
     */
    private void handleViewProfile() {
        System.out.println("\n==========================================");
        System.out.println("           User Profile");
        System.out.println("==========================================");
        System.out.println("User ID:      " + currentUser.getUserId());
        System.out.println("Username:     " + currentUser.getUsername());
        System.out.println("Full Name:    " + currentUser.getFullName());
        System.out.println("Email:        " + currentUser.getEmail());
        System.out.println("Phone:        " + currentUser.getPhoneNumber());
        System.out.println("User Type:    " + currentUser.getUserType().toUpperCase());
        System.out.println();
        
        System.out.print("Press Enter to continue...");
        scanner.nextLine();
    }

    /**
     * Handle user logout
     */
    private void handleLogout() {
        System.out.println("\nLogging out...");
        System.out.println("Goodbye, " + currentUser.getFullName() + "!");
        authUI.logout();
    }

    private boolean isAdmin() {
        return currentUser.getUserType() != null && currentUser.getUserType().equalsIgnoreCase("admin");
    }

    private void handleAdminPanel() {
        boolean back = false;
        while (!back) {
            System.out.println("\n========== Admin Panel ==========");
            System.out.println("1. List all users");
            System.out.println("2. Add user");
            System.out.println("3. Delete user");
            System.out.println("4. View scroll stats");
            System.out.println("5. Make admin/general user");
            System.out.println("6. Back");
            System.out.print("Select: ");
            int choice = getMenuChoice(1, 6);
            switch (choice) {
                case 1 -> adminListUsers();
                case 2 -> adminAddUser();
                case 3 -> adminDeleteUser();
                case 4 -> adminViewScrollStats();
                case 5 -> adminToggleUserType();
                case 6 -> back = true;
            }
        }
    }

    private void adminListUsers() {
        UserRepository repo = new UserRepository();
        JSONObject all = repo.listAllUsers();
        if (all.isEmpty()) {
            System.out.println("No users found.");
            return;
        }
        System.out.println("\nUsers:");
        for (String id : all.keySet()) {
            JSONObject u = all.getJSONObject(id);
            String username = u.optString("username", "");
            String email = u.optString("email", "");
            String phone = u.optString("phone_number", "");
            String name = u.optString("full_name", "");
            String type = u.optString("user_type", "");
            System.out.printf("- [%s] %s (%s) %s, %s, type=%s%n", id, username, name, email, phone, type);
        }
    }

    private void adminAddUser() {
        UserRepository userRepo = new UserRepository();
        PasswordRepository pwdRepo = new PasswordRepository();

        System.out.print("User ID (unique, blank = auto): ");
        String userId = scanner.nextLine().trim();
        if (userId.isEmpty()) userId = userRepo.generateUserId();
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Phone: ");
        String phone = scanner.nextLine().trim();
        System.out.print("Full Name: ");
        String fullName = scanner.nextLine().trim();
        System.out.print("User Type (admin/user): ");
        String userType = scanner.nextLine().trim();

        internal.models.schemas.User u = new internal.models.schemas.User(userId, username, email, phone, fullName, userType);
        boolean ok = userRepo.saveUser(u);
        if (!ok) {
            System.out.println("Failed to add user (duplicate username or ID)");
            return;
        }
        pwdRepo.savePassword(userId, password);
        System.out.println("User added: " + username + " [" + userId + "]");
    }

    private void adminDeleteUser() {
        System.out.print("Enter user ID to delete: ");
        String userId = scanner.nextLine().trim();
        if (userId.equals(currentUser.getUserId())) {
            System.out.println("Cannot delete the currently logged-in admin.");
            return;
        }
        UserRepository userRepo = new UserRepository();
        PasswordRepository pwdRepo = new PasswordRepository();
        boolean removed = userRepo.deleteUserById(userId);
        boolean removedPwd = pwdRepo.deletePassword(userId);
        if (removed || removedPwd) {
            System.out.println("User deleted (and credentials removed if present).");
        } else {
            System.out.println("No such user ID.");
        }
    }

    private void adminViewScrollStats() {
        // Read scroll.json and summarise upload/download counts per scroll
        File table = new File(Schema.DATABASE.tableName(), Schema.SCROLLS.tableName());
        try {
            if (!table.exists() || table.length() == 0) {
                System.out.println("No scroll data available.");
                return;
            }
            FileReader r = new FileReader(table);
            JSONObject all = new JSONObject(new JSONTokener(r));
            r.close();
            if (all.isEmpty()) {
                System.out.println("No scroll data available.");
                return;
            }
            System.out.println("\nScroll stats:");
            for (String sid : all.keySet()) {
                JSONObject m = all.getJSONObject(sid);
                String title = m.optString("title", sid);
                String owner = m.optString("owner_id", "");
                long uploads = m.optLong("upload_count", 0);
                long downloads = m.optLong("download_count", 0);
                long size = m.optLong("size_bytes", 0);
                String type = m.optString("type", "");
                System.out.printf("- %s | owner=%s | type=%s | size=%d | uploads=%d | downloads=%d%n",
                    title, owner, type, size, uploads, downloads);
            }
        } catch (IOException e) {
            System.out.println("Failed to read scroll stats: " + e.getMessage());
        }
    }

    private void adminToggleUserType() {
        System.out.print("Enter user ID to change type: ");
        String userId = scanner.nextLine().trim();
        UserRepository repo = new UserRepository();
        JSONObject all = repo.listAllUsers();
        if (!all.has(userId)) {
            System.out.println("No such user ID.");
            return;
        }
        JSONObject u = all.getJSONObject(userId);
        String currentType = u.optString("user_type", "user");
        System.out.println("Current type: " + currentType);
        System.out.print("New type (admin/user): ");
        String newType = scanner.nextLine().trim();
        u.put("user_type", newType);
        // write back
        try {
            java.io.FileWriter w = new java.io.FileWriter(new java.io.File(Schema.DATABASE.tableName(), Schema.USERS.tableName()));
            w.write(all.toString(2));
            w.close();
            System.out.println("Updated user type.");
        } catch (IOException e) {
            System.out.println("Failed to update: " + e.getMessage());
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
     * Get the current logged-in user
     * Useful for extensions that need to check user permissions
     * 
     * @return current user
     */
    public User getCurrentUser() {
        return currentUser;
    }
}

