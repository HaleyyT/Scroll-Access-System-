package ui;

import internal.models.schemas.User;

import java.util.Scanner;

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

            int choice = getMenuChoice(1, 2);

            switch (choice) {
                case 1 -> handleViewProfile();
                case 2 -> {
                    handleLogout();
                    running = false;
                }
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
        // if (currentUser.getUserType().equals("admin")) {
        //     System.out.println("6. Admin Panel");
        // }
        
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

