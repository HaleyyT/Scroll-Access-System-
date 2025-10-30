package ui;

import java.util.Scanner;
import org.json.JSONObject;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import org.json.JSONTokener;

import internal.models.schemas.User;
import internal.models.Schema;
import internal.query.Request;
import internal.query.Response;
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
    private User currentUser;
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

            int max = isAdmin() ? 4 : 3;
            int choice = getMenuChoice(1, max);

            switch (choice) {
                case 1 -> handleViewProfile();
                case 2 -> handleEditProfile();
                case 3 -> { handleLogout(); running = false; }
                case 4 -> { if (isAdmin()) handleAdminPanel(); }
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
     * - Scroll browsing
     * - Upload scroll
     * - Download scroll
     * - Admin features (if user.getUserType().equals("admin"))
     * etc.
     */
    private void displayMenu() {
        System.out.println("\n--------------------------");
        System.out.println("|     Main Menu          |");
        System.out.println("--------------------------");
        System.out.println("1. View Profile");
        System.out.println("2. Edit Profile");
        System.out.println("3. Logout");

        
        // TODO: Future menu items to be added here
        // System.out.println("4. Browse Scrolls");
        // System.out.println("5. Upload Scroll");
        // System.out.println("6. Download Scroll");

        // }
        
        if (isAdmin()) {
            System.out.println("4. Admin Panel");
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
     * Handle editing user profile
     * Allows users to update their email, phone number, and full name
     */
    private void handleEditProfile() {
        System.out.println("\n==========================================");
        System.out.println("           Edit Profile");
        System.out.println("==========================================");
        System.out.println("Current Information:");
        System.out.println("Full Name:    " + currentUser.getFullName());
        System.out.println("Email:        " + currentUser.getEmail());
        System.out.println("Phone:        " + currentUser.getPhoneNumber());
        System.out.println("\nNote: Username and User ID cannot be changed.");
        System.out.println("Press Enter to keep current value, or type new value to update.");
        System.out.println();

        // Edit full name
        System.out.print("New Full Name [" + currentUser.getFullName() + "]: ");
        String newFullName = scanner.nextLine().trim();
        if (newFullName.isEmpty()) {
            newFullName = currentUser.getFullName();
        }

        // Edit email with validation
        String newEmail;
        while (true) {
            System.out.print("New Email [" + currentUser.getEmail() + "]: ");
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                newEmail = currentUser.getEmail();
                break;
            } else if (isValidEmail(input)) {
                newEmail = input;
                break;
            } else {
                System.out.println("✗ Invalid email format. Please enter a valid email address.");
            }
        }

        // Edit phone number with validation
        String newPhoneNumber;
        while (true) {
            System.out.print("New Phone Number [" + currentUser.getPhoneNumber() + "]: ");
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                newPhoneNumber = currentUser.getPhoneNumber();
                break;
            } else if (isValidAustralianPhone(input)) {
                newPhoneNumber = input;
                break;
            } else {
                System.out.println("✗ Invalid Australian phone number. Please use format: 04XX XXX XXX or +61 4XX XXX XXX");
            }
        }

        // Check if anything changed
        boolean changed = !newFullName.equals(currentUser.getFullName()) ||
                         !newEmail.equals(currentUser.getEmail()) ||
                         !newPhoneNumber.equals(currentUser.getPhoneNumber());

        if (!changed) {
            System.out.println("\nNo changes made to profile.");
            System.out.print("Press Enter to continue...");
            scanner.nextLine();
            return;
        }

        // Confirm changes
        System.out.println("\n--- Confirm Changes ---");
        System.out.println("Full Name:    " + newFullName);
        System.out.println("Email:        " + newEmail);
        System.out.println("Phone:        " + newPhoneNumber);
        System.out.print("\nSave changes? (yes/no): ");
        String confirm = scanner.nextLine().trim().toLowerCase();

        if (!confirm.equals("yes") && !confirm.equals("y")) {
            System.out.println("\nProfile update cancelled.");
            System.out.print("Press Enter to continue...");
            scanner.nextLine();
            return;
        }

        // Update user in database
        UserRepository userRepo = new UserRepository();
        JSONObject updateData = new JSONObject();
        updateData.put("email", newEmail);
        updateData.put("phone_number", newPhoneNumber);
        updateData.put("full_name", newFullName);

        Request updateRequest = new Request(Schema.USERS.tableName())
            .recordId(currentUser.getUserId())
            .data(updateData);

        Response response = internal.models.Database.getInstance().modify(updateRequest);

        if (response.isSuccess()) {
            // Update the current user object with new values
            currentUser = new User(
                currentUser.getUserId(),
                currentUser.getUsername(),
                newEmail,
                newPhoneNumber,
                newFullName,
                currentUser.getUserType()
            );
            
            System.out.println("\n✓ Profile updated successfully!");
            System.out.println("Your changes are now active.");
        } else {
            System.out.println("\n✗ Failed to update profile: " + response.getMessage());
        }

        System.out.print("\nPress Enter to continue...");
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
        System.out.println("\n========== Scroll Statistics ==========");
        
        // Read scroll data directly from database
        Request req = new Request(Schema.SCROLLS.tableName());
        Response resp = internal.models.Database.getInstance().read(req);
        
        if (!resp.isSuccess() || !(resp.getData() instanceof JSONObject)) {
            System.out.println("No scrolls found in the system.");
            System.out.print("\nPress Enter to continue...");
            scanner.nextLine();
            return;
        }
        
        JSONObject scrolls = (JSONObject) resp.getData();
        if (scrolls.isEmpty()) {
            System.out.println("No scrolls found in the system.");
            System.out.print("\nPress Enter to continue...");
            scanner.nextLine();
            return;
        }
        
        // Interactive filtering and pagination
        System.out.print("Enter search keyword (title/owner, blank for all): ");
        String keyword = scanner.nextLine().trim().toLowerCase();
        
        System.out.print("Filter by type (pdf/text, blank for all): ");
        String typeFilter = scanner.nextLine().trim().toLowerCase();
        String mimeFilter = switch (typeFilter) {
            case "pdf" -> "application/pdf";
            case "text" -> "text/plain";
            default -> null;
        };
        
        // Collect all scroll entries
        java.util.List<JSONObject> allScrolls = new java.util.ArrayList<>();
        for (String id : scrolls.keySet()) {
            JSONObject scroll = scrolls.getJSONObject(id);
            scroll.put("id", id); // Add ID to the object for display
            
            // Apply filters
            boolean matches = true;
            
            // Keyword filter
            if (!keyword.isEmpty()) {
                String title = scroll.optString("title", "").toLowerCase();
                String owner = scroll.optString("user_id", "").toLowerCase();
                if (!title.contains(keyword) && !owner.contains(keyword) && !id.toLowerCase().contains(keyword)) {
                    matches = false;
                }
            }
            
            // MIME type filter
            if (mimeFilter != null) {
                String scrollType = scroll.optString("type", "");
                if (!scrollType.equals(mimeFilter)) {
                    matches = false;
                }
            }
            
            if (matches) {
                allScrolls.add(scroll);
            }
        }
        
        if (allScrolls.isEmpty()) {
            System.out.println("\nNo scrolls match your filters.");
            System.out.print("\nPress Enter to continue...");
            scanner.nextLine();
            return;
        }
        
        // Pagination
        int pageSize = 10;
        int currentPage = 0;
        int totalPages = (int) Math.ceil((double) allScrolls.size() / pageSize);
        
        System.out.println("\nCOMMANDS: n (next page) | p (previous page) | q (quit)");
        
        boolean viewing = true;
        while (viewing) {
            // Display current page
            int startIdx = currentPage * pageSize;
            int endIdx = Math.min(startIdx + pageSize, allScrolls.size());
            
            System.out.println("\n" + "=".repeat(120));
            System.out.printf("%-36s | %-25s | %-15s | %-12s | %-10s | %-10s%n", 
                "ID", "Title", "Owner", "Type", "Downloads", "Uploads");
            System.out.println("=".repeat(120));
            
            for (int i = startIdx; i < endIdx; i++) {
                JSONObject scroll = allScrolls.get(i);
                String id = scroll.optString("id", "N/A");
                String title = scroll.optString("title", "N/A");
                String owner = scroll.optString("user_id", "N/A");
                String type = scroll.optString("type", "N/A");
                long downloads = scroll.optLong("download_count", 0);
                long uploads = scroll.optLong("upload_count", 0);
                
                // Truncate long values for display
                if (id.length() > 36) id = id.substring(0, 33) + "...";
                if (title.length() > 25) title = title.substring(0, 22) + "...";
                if (owner.length() > 15) owner = owner.substring(0, 12) + "...";
                if (type.length() > 12) type = type.substring(0, 9) + "...";
                
                System.out.printf("%-36s | %-25s | %-15s | %-12s | %-10d | %-10d%n",
                    id, title, owner, type, downloads, uploads);
            }
            
            System.out.println("=".repeat(120));
            
            // Calculate totals
            long totalDownloads = 0;
            long totalUploads = 0;
            for (JSONObject scroll : allScrolls) {
                totalDownloads += scroll.optLong("download_count", 0);
                totalUploads += scroll.optLong("upload_count", 0);
            }
            
            System.out.printf("\nShowing %d-%d of %d scrolls (page %d of %d)%n",
                startIdx + 1, endIdx, allScrolls.size(), currentPage + 1, totalPages);
            System.out.printf("Total Downloads: %d | Total Uploads: %d%n", totalDownloads, totalUploads);
            System.out.print("\n> ");
            
            String cmd = scanner.nextLine().trim().toLowerCase();
            switch (cmd) {
                case "n" -> {
                    if (currentPage < totalPages - 1) {
                        currentPage++;
                    } else {
                        System.out.println("Already on last page.");
                    }
                }
                case "p" -> {
                    if (currentPage > 0) {
                        currentPage--;
                    } else {
                        System.out.println("Already on first page.");
                    }
                }
                case "q" -> viewing = false;
                default -> System.out.println("Unknown command. Use: n (next) | p (previous) | q (quit)");
            }
        }
        
        System.out.println("\nReturning to admin panel...");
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
}

