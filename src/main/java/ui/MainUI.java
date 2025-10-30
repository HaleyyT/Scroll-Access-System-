package ui;

import java.util.Scanner;
import org.json.JSONObject;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import org.json.JSONTokener;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayList;

import internal.models.schemas.User;
import internal.models.Schema;
import internal.query.Request;
import internal.query.Response;
import auth.repository.UserRepository;
import auth.repository.PasswordRepository;
import scroll.service.ScrollService;
import scroll.model.ScrollId;
import scroll.model.Scroll;
import bootstrap.Bootstrap;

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

            int max = isAdmin() ? 9 : 8;
            int choice = getMenuChoice(1, max);

            switch (choice) {
                case 1 -> handleViewProfile();
                case 2 -> handleEditProfile();
                case 3 -> handleBrowseScrolls();
                case 4 -> handleUploadScroll();
                case 5 -> handleDownloadScroll();
                case 6 -> handleViewMyScrolls();
                case 7 -> handleEditMyScroll();
                case 8 -> { handleLogout(); running = false; }
                case 9 -> { if (isAdmin()) handleAdminPanel(); }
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
        System.out.println("3. Browse All Scrolls");
        System.out.println("4. Upload Scroll");
        System.out.println("5. Download Scroll");
        System.out.println("6. View My Scrolls");
        System.out.println("7. Edit/Delete My Scrolls");
        System.out.println("8. Logout");
        
        if (isAdmin()) {
            System.out.println("9. Admin Panel");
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
     * Handle browsing all scrolls (similar to guest view)
     */
    private void handleBrowseScrolls() {
        System.out.println("\n==========================================");
        System.out.println("          Browse All Scrolls");
        System.out.println("==========================================");
        
        try {
            GuestViewScroll.showTable();
            System.out.println("\nYou can now search and filter scrolls.");
            GuestViewScroll.searchAndFilter();
        } catch (Exception e) {
            System.out.println("\n✗ Error accessing scroll database: " + e.getMessage());
        }
        
        System.out.println("\nReturning to main menu...");
        System.out.print("Press Enter to continue...");
        scanner.nextLine();
    }

    /**
     * Handle uploading a new scroll
     */
    private void handleUploadScroll() {
        System.out.println("\n==========================================");
        System.out.println("           Upload Scroll");
        System.out.println("==========================================");
        
        System.out.print("Scroll Title: ");
        String title = scanner.nextLine().trim();
        
        if (title.isEmpty()) {
            System.out.println("\n✗ Title cannot be empty.");
            System.out.print("Press Enter to continue...");
            scanner.nextLine();
            return;
        }
        
        System.out.println("\nSelect Content Type:");
        System.out.println("1. Text (text/plain)");
        System.out.println("2. PDF (application/pdf)");
        System.out.print("Choice: ");
        String typeChoice = scanner.nextLine().trim();
        
        String mimeType;
        if (typeChoice.equals("1")) {
            mimeType = "text/plain";
        } else if (typeChoice.equals("2")) {
            mimeType = "application/pdf";
        } else {
            System.out.println("\n✗ Invalid content type choice.");
            System.out.print("Press Enter to continue...");
            scanner.nextLine();
            return;
        }
        
        System.out.println("\nChoose input method:");
        System.out.println("1. Enter content directly (text only)");
        System.out.println("2. Upload from file");
        System.out.print("Choice: ");
        String inputChoice = scanner.nextLine().trim();
        
        byte[] content;
        
        if (inputChoice.equals("1")) {
            if (!mimeType.equals("text/plain")) {
                System.out.println("\n✗ Direct input is only available for text content.");
                System.out.print("Press Enter to continue...");
                scanner.nextLine();
                return;
            }
            
            System.out.println("\nEnter your content (type 'END' on a new line to finish):");
            StringBuilder contentBuilder = new StringBuilder();
            while (true) {
                String line = scanner.nextLine();
                if (line.equals("END")) {
                    break;
                }
                contentBuilder.append(line).append("\n");
            }
            content = contentBuilder.toString().getBytes();
        } else if (inputChoice.equals("2")) {
            System.out.print("Enter file path: ");
            String filePath = scanner.nextLine().trim();
            
            try {
                Path path = Path.of(filePath);
                if (!Files.exists(path)) {
                    System.out.println("\n✗ File not found: " + filePath);
                    System.out.print("Press Enter to continue...");
                    scanner.nextLine();
                    return;
                }
                content = Files.readAllBytes(path);
            } catch (IOException e) {
                System.out.println("\n✗ Error reading file: " + e.getMessage());
                System.out.print("Press Enter to continue...");
                scanner.nextLine();
                return;
            }
        } else {
            System.out.println("\n✗ Invalid input method choice.");
            System.out.print("Press Enter to continue...");
            scanner.nextLine();
            return;
        }
        
        // Upload the scroll
        try {
            ScrollService scrollService = Bootstrap.scrollService();
            ScrollId scrollId = scrollService.upload(title, currentUser.getUserId(), mimeType, content);
            System.out.println("\n✓ Scroll uploaded successfully!");
            System.out.println("Scroll ID: " + scrollId.value());
            System.out.println("Title: " + title);
            System.out.println("Type: " + mimeType);
            System.out.println("Size: " + content.length + " bytes");
        } catch (IllegalArgumentException e) {
            String errorMsg = switch (e.getMessage()) {
                case "bad_title" -> "Invalid title";
                case "bad_owner" -> "Invalid owner ID";
                case "unsupported_type" -> "Unsupported content type. Only text/plain and application/pdf are supported.";
                case "empty_content" -> "Content cannot be empty";
                case "too_large" -> "File too large. Maximum size is 1 MB.";
                default -> e.getMessage();
            };
            System.out.println("\n✗ Upload failed: " + errorMsg);
        } catch (Exception e) {
            System.out.println("\n✗ Upload failed: " + e.getMessage());
        }
        
        System.out.print("\nPress Enter to continue...");
        scanner.nextLine();
    }

    /**
     * Handle downloading a scroll to local filesystem
     */
    private void handleDownloadScroll() {
        System.out.println("\n==========================================");
        System.out.println("          Download Scroll");
        System.out.println("==========================================");
        
        try {
            ScrollService scrollService = Bootstrap.scrollService();
            List<Scroll> allScrolls = scrollService.list();
            
            if (allScrolls.isEmpty()) {
                System.out.println("No scrolls available to download.");
                System.out.print("\nPress Enter to continue...");
                scanner.nextLine();
                return;
            }
            
            // Pagination
            int pageSize = 10;
            int currentPage = 0;
            int totalPages = (int) Math.ceil((double) allScrolls.size() / pageSize);
            
            boolean browsing = true;
            while (browsing) {
                // Display current page
                int startIdx = currentPage * pageSize;
                int endIdx = Math.min(startIdx + pageSize, allScrolls.size());
                
                System.out.println("\n" + "=".repeat(120));
                System.out.printf("%-5s | %-36s | %-25s | %-15s | %-12s | %-10s%n", 
                    "No.", "ID", "Title", "Owner", "Type", "Size");
                System.out.println("=".repeat(120));
                
                for (int i = startIdx; i < endIdx; i++) {
                    Scroll scroll = allScrolls.get(i);
                    String id = scroll.id().value();
                    String title = scroll.title();
                    String owner = scroll.ownerId();
                    String type = scroll.type();
                    
                    if (id.length() > 36) id = id.substring(0, 33) + "...";
                    if (title.length() > 25) title = title.substring(0, 22) + "...";
                    if (owner.length() > 15) owner = owner.substring(0, 12) + "...";
                    if (type.length() > 12) type = type.substring(0, 9) + "...";
                    
                    System.out.printf("%-5d | %-36s | %-25s | %-15s | %-12s | %-10d%n",
                        i + 1, id, title, owner, type, scroll.sizeBytes());
                }
                
                System.out.println("=".repeat(120));
                System.out.printf("\nShowing %d-%d of %d scrolls (page %d of %d)%n",
                    startIdx + 1, endIdx, allScrolls.size(), currentPage + 1, totalPages);
                
                System.out.println("\nCOMMANDS:");
                System.out.println("  download <number> - Download scroll by number");
                System.out.println("  n                 - Next page");
                System.out.println("  p                 - Previous page");
                System.out.println("  q                 - Quit to main menu");
                System.out.print("\n> ");
                
                String cmd = scanner.nextLine().trim().toLowerCase();
                
                if (cmd.equals("q")) {
                    browsing = false;
                } else if (cmd.equals("n")) {
                    if (currentPage < totalPages - 1) {
                        currentPage++;
                    } else {
                        System.out.println("Already on last page.");
                    }
                } else if (cmd.equals("p")) {
                    if (currentPage > 0) {
                        currentPage--;
                    } else {
                        System.out.println("Already on first page.");
                    }
                } else if (cmd.startsWith("download ")) {
                    try {
                        int num = Integer.parseInt(cmd.substring(9).trim());
                        if (num >= 1 && num <= allScrolls.size()) {
                            downloadScrollToFile(allScrolls.get(num - 1));
                        } else {
                            System.out.println("Invalid scroll number.");
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number format.");
                    }
                } else {
                    System.out.println("Unknown command.");
                }
            }
            
        } catch (Exception e) {
            System.out.println("\n✗ Error: " + e.getMessage());
        }
        
        System.out.println("\nReturning to main menu...");
    }

    /**
     * Download a specific scroll to a file
     */
    private void downloadScrollToFile(Scroll scroll) {
        System.out.println("\n========== Download Scroll ==========");
        System.out.println("ID:    " + scroll.id().value());
        System.out.println("Title: " + scroll.title());
        System.out.println("Owner: " + scroll.ownerId());
        System.out.println("Type:  " + scroll.type());
        System.out.println("Size:  " + scroll.sizeBytes() + " bytes");
        
        // Suggest a filename based on title and type
        String extension = scroll.type().equals("text/plain") ? ".txt" : ".pdf";
        String suggestedFilename = scroll.title().replaceAll("[^a-zA-Z0-9.-]", "_") + extension;
        
        System.out.println("\nSuggested filename: " + suggestedFilename);
        System.out.print("Enter download path (or press Enter to use suggested name): ");
        String filePath = scanner.nextLine().trim();
        
        if (filePath.isEmpty()) {
            filePath = suggestedFilename;
        }
        
        try {
            ScrollService scrollService = Bootstrap.scrollService();
            Scroll fullScroll = scrollService.download(scroll.id());
            
            Path outputPath = Path.of(filePath);
            Files.write(outputPath, fullScroll.content());
            
            System.out.println("\n✓ Scroll downloaded successfully!");
            System.out.println("Saved to: " + outputPath.toAbsolutePath());
            System.out.println("File size: " + fullScroll.content().length + " bytes");
            
        } catch (IOException e) {
            System.out.println("\n✗ Error saving file: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("\n✗ Error downloading scroll: " + e.getMessage());
        }
        
        System.out.print("\nPress Enter to continue...");
        scanner.nextLine();
    }

    /**
     * Handle viewing only the current user's scrolls
     */
    private void handleViewMyScrolls() {
        System.out.println("\n==========================================");
        System.out.println("           My Scrolls");
        System.out.println("==========================================");
        
        try {
            ScrollService scrollService = Bootstrap.scrollService();
            List<Scroll> allScrolls = scrollService.list();
            
            // Filter to only show current user's scrolls
            List<Scroll> myScrolls = allScrolls.stream()
                .filter(s -> s.ownerId().equals(currentUser.getUserId()))
                .toList();
            
            if (myScrolls.isEmpty()) {
                System.out.println("You have not uploaded any scrolls yet.");
                System.out.print("\nPress Enter to continue...");
                scanner.nextLine();
                return;
            }
            
            // Display scrolls
            System.out.println("\nYour Scrolls:");
            System.out.println("=".repeat(100));
            System.out.printf("%-5s | %-36s | %-25s | %-12s | %-10s%n", 
                "No.", "ID", "Title", "Type", "Size");
            System.out.println("=".repeat(100));
            
            for (int i = 0; i < myScrolls.size(); i++) {
                Scroll scroll = myScrolls.get(i);
                String id = scroll.id().value();
                String title = scroll.title();
                String type = scroll.type();
                
                if (id.length() > 36) id = id.substring(0, 33) + "...";
                if (title.length() > 25) title = title.substring(0, 22) + "...";
                if (type.length() > 12) type = type.substring(0, 9) + "...";
                
                System.out.printf("%-5d | %-36s | %-25s | %-12s | %-10d%n",
                    i + 1, id, title, type, scroll.sizeBytes());
            }
            System.out.println("=".repeat(100));
            System.out.println("\nTotal: " + myScrolls.size() + " scroll(s)");
            
        } catch (Exception e) {
            System.out.println("\n✗ Error loading scrolls: " + e.getMessage());
        }
        
        System.out.print("\nPress Enter to continue...");
        scanner.nextLine();
    }

    /**
     * Handle editing or deleting user's own scrolls
     */
    private void handleEditMyScroll() {
        System.out.println("\n==========================================");
        System.out.println("        Edit/Delete My Scrolls");
        System.out.println("==========================================");
        
        try {
            ScrollService scrollService = Bootstrap.scrollService();
            List<Scroll> allScrolls = scrollService.list();
            
            // Filter to only show current user's scrolls
            List<Scroll> myScrolls = allScrolls.stream()
                .filter(s -> s.ownerId().equals(currentUser.getUserId()))
                .toList();
            
            if (myScrolls.isEmpty()) {
                System.out.println("You have not uploaded any scrolls yet.");
                System.out.print("\nPress Enter to continue...");
                scanner.nextLine();
                return;
            }
            
            // Pagination
            int pageSize = 10;
            int currentPage = 0;
            int totalPages = (int) Math.ceil((double) myScrolls.size() / pageSize);
            
            boolean managing = true;
            while (managing) {
                // Display current page
                int startIdx = currentPage * pageSize;
                int endIdx = Math.min(startIdx + pageSize, myScrolls.size());
                
                System.out.println("\n" + "=".repeat(110));
                System.out.printf("%-5s | %-36s | %-25s | %-12s | %-10s | %-15s%n", 
                    "No.", "ID", "Title", "Type", "Size", "Uploaded");
                System.out.println("=".repeat(110));
                
                for (int i = startIdx; i < endIdx; i++) {
                    Scroll scroll = myScrolls.get(i);
                    String id = scroll.id().value();
                    String title = scroll.title();
                    String type = scroll.type();
                    String uploaded = scroll.uploadedAt().toString().substring(0, 10);
                    
                    if (id.length() > 36) id = id.substring(0, 33) + "...";
                    if (title.length() > 25) title = title.substring(0, 22) + "...";
                    if (type.length() > 12) type = type.substring(0, 9) + "...";
                    
                    System.out.printf("%-5d | %-36s | %-25s | %-12s | %-10d | %-15s%n",
                        i + 1, id, title, type, scroll.sizeBytes(), uploaded);
                }
                
                System.out.println("=".repeat(110));
                System.out.printf("\nShowing %d-%d of %d scrolls (page %d of %d)%n",
                    startIdx + 1, endIdx, myScrolls.size(), currentPage + 1, totalPages);
                
                System.out.println("\nCOMMANDS:");
                System.out.println("  edit <number>   - Edit scroll by number");
                System.out.println("  delete <number> - Delete scroll by number");
                System.out.println("  n               - Next page");
                System.out.println("  p               - Previous page");
                System.out.println("  q               - Quit to main menu");
                System.out.print("\n> ");
                
                String cmd = scanner.nextLine().trim().toLowerCase();
                
                if (cmd.equals("q")) {
                    managing = false;
                } else if (cmd.equals("n")) {
                    if (currentPage < totalPages - 1) {
                        currentPage++;
                    } else {
                        System.out.println("Already on last page.");
                    }
                } else if (cmd.equals("p")) {
                    if (currentPage > 0) {
                        currentPage--;
                    } else {
                        System.out.println("Already on first page.");
                    }
                } else if (cmd.startsWith("edit ")) {
                    try {
                        int num = Integer.parseInt(cmd.substring(5).trim());
                        if (num >= 1 && num <= myScrolls.size()) {
                            editScroll(myScrolls.get(num - 1));
                            // Reload scrolls after edit
                            allScrolls = scrollService.list();
                            myScrolls = allScrolls.stream()
                                .filter(s -> s.ownerId().equals(currentUser.getUserId()))
                                .toList();
                            totalPages = (int) Math.ceil((double) myScrolls.size() / pageSize);
                        } else {
                            System.out.println("Invalid scroll number.");
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number format.");
                    }
                } else if (cmd.startsWith("delete ")) {
                    try {
                        int num = Integer.parseInt(cmd.substring(7).trim());
                        if (num >= 1 && num <= myScrolls.size()) {
                            deleteScroll(myScrolls.get(num - 1));
                            // Reload scrolls after delete
                            allScrolls = scrollService.list();
                            myScrolls = allScrolls.stream()
                                .filter(s -> s.ownerId().equals(currentUser.getUserId()))
                                .toList();
                            if (myScrolls.isEmpty()) {
                                System.out.println("\nYou have no more scrolls.");
                                managing = false;
                            } else {
                                totalPages = (int) Math.ceil((double) myScrolls.size() / pageSize);
                                // Adjust current page if needed
                                if (currentPage >= totalPages) {
                                    currentPage = Math.max(0, totalPages - 1);
                                }
                            }
                        } else {
                            System.out.println("Invalid scroll number.");
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number format.");
                    }
                } else {
                    System.out.println("Unknown command.");
                }
            }
            
        } catch (Exception e) {
            System.out.println("\n✗ Error: " + e.getMessage());
        }
        
        System.out.println("\nReturning to main menu...");
    }

    /**
     * Edit a specific scroll
     */
    private void editScroll(Scroll scroll) {
        System.out.println("\n========== Edit Scroll ==========");
        System.out.println("ID:    " + scroll.id().value());
        System.out.println("Title: " + scroll.title());
        System.out.println("Type:  " + scroll.type());
        System.out.println("Size:  " + scroll.sizeBytes() + " bytes");
        
        System.out.println("\nWhat would you like to edit?");
        System.out.println("1. Change title only");
        System.out.println("2. Change type only");
        System.out.println("3. Replace content (upload new file)");
        System.out.println("4. Cancel");
        System.out.print("Choice: ");
        
        String choice = scanner.nextLine().trim();
        
        try {
            ScrollService scrollService = Bootstrap.scrollService();
            
            // Get old upload and download counts before deletion
            long oldUploadCount = getScrollUploadCount(scroll.id().value());
            long oldDownloadCount = getScrollDownloadCount(scroll.id().value());
            
            if (choice.equals("1")) {
                // Change title
                System.out.print("New title: ");
                String newTitle = scanner.nextLine().trim();
                
                if (newTitle.isEmpty()) {
                    System.out.println("✗ Title cannot be empty.");
                    return;
                }
                
                // Delete old scroll and create new one with same content
                Scroll oldScroll = scrollService.download(scroll.id());
                scrollService.delete(scroll.id());
                ScrollId newScrollId = scrollService.upload(newTitle, currentUser.getUserId(), scroll.type(), oldScroll.content());
                
                // Increment upload count and restore download count
                updateScrollCounts(newScrollId.value(), oldUploadCount + 1, oldDownloadCount);
                
                System.out.println("✓ Title updated successfully!");
                
            } else if (choice.equals("2")) {
                // Change type
                System.out.println("Select new type:");
                System.out.println("1. Text (text/plain)");
                System.out.println("2. PDF (application/pdf)");
                System.out.print("Choice: ");
                String typeChoice = scanner.nextLine().trim();
                
                String newType;
                if (typeChoice.equals("1")) {
                    newType = "text/plain";
                } else if (typeChoice.equals("2")) {
                    newType = "application/pdf";
                } else {
                    System.out.println("✗ Invalid type choice.");
                    return;
                }
                
                // Delete old scroll and create new one with new type
                Scroll oldScroll = scrollService.download(scroll.id());
                scrollService.delete(scroll.id());
                ScrollId newScrollId = scrollService.upload(scroll.title(), currentUser.getUserId(), newType, oldScroll.content());
                
                // Increment upload count and restore download count
                updateScrollCounts(newScrollId.value(), oldUploadCount + 1, oldDownloadCount);
                
                System.out.println("✓ Type updated successfully!");
                
            } else if (choice.equals("3")) {
                // Replace content
                System.out.println("\nChoose input method:");
                System.out.println("1. Enter content directly (text only)");
                System.out.println("2. Upload from file");
                System.out.print("Choice: ");
                String inputChoice = scanner.nextLine().trim();
                
                byte[] newContent;
                
                if (inputChoice.equals("1")) {
                    if (!scroll.type().equals("text/plain")) {
                        System.out.println("✗ Direct input is only available for text content.");
                        return;
                    }
                    
                    System.out.println("\nEnter your content (type 'END' on a new line to finish):");
                    StringBuilder contentBuilder = new StringBuilder();
                    while (true) {
                        String line = scanner.nextLine();
                        if (line.equals("END")) {
                            break;
                        }
                        contentBuilder.append(line).append("\n");
                    }
                    newContent = contentBuilder.toString().getBytes();
                } else if (inputChoice.equals("2")) {
                    System.out.print("Enter file path: ");
                    String filePath = scanner.nextLine().trim();
                    
                    try {
                        Path path = Path.of(filePath);
                        if (!Files.exists(path)) {
                            System.out.println("✗ File not found: " + filePath);
                            return;
                        }
                        newContent = Files.readAllBytes(path);
                    } catch (IOException e) {
                        System.out.println("✗ Error reading file: " + e.getMessage());
                        return;
                    }
                } else {
                    System.out.println("✗ Invalid input method choice.");
                    return;
                }
                
                // Delete old scroll and create new one with new content
                scrollService.delete(scroll.id());
                ScrollId newScrollId = scrollService.upload(scroll.title(), currentUser.getUserId(), scroll.type(), newContent);
                
                // Increment upload count and restore download count
                updateScrollCounts(newScrollId.value(), oldUploadCount + 1, oldDownloadCount);
                
                System.out.println("✓ Content updated successfully!");
                
            } else if (choice.equals("4")) {
                System.out.println("Edit cancelled.");
                return;
            } else {
                System.out.println("✗ Invalid choice.");
                return;
            }
            
        } catch (Exception e) {
            System.out.println("✗ Error updating scroll: " + e.getMessage());
        }
        
        System.out.print("\nPress Enter to continue...");
        scanner.nextLine();
    }
    
    /**
     * Get the upload count for a scroll from the database
     */
    private long getScrollUploadCount(String scrollId) {
        try {
            Request request = new Request(Schema.SCROLLS.tableName());
            Response response = internal.models.Database.getInstance().read(request);
            
            if (response.isSuccess() && response.getData() instanceof JSONObject) {
                JSONObject scrolls = (JSONObject) response.getData();
                if (scrolls.has(scrollId)) {
                    JSONObject scroll = scrolls.getJSONObject(scrollId);
                    return scroll.optLong("upload_count", 1);
                }
            }
        } catch (Exception e) {
            // Return default if error
        }
        return 1; // Default if not found
    }
    
    /**
     * Get the download count for a scroll from the database
     */
    private long getScrollDownloadCount(String scrollId) {
        try {
            Request request = new Request(Schema.SCROLLS.tableName());
            Response response = internal.models.Database.getInstance().read(request);
            
            if (response.isSuccess() && response.getData() instanceof JSONObject) {
                JSONObject scrolls = (JSONObject) response.getData();
                if (scrolls.has(scrollId)) {
                    JSONObject scroll = scrolls.getJSONObject(scrollId);
                    return scroll.optLong("download_count", 0);
                }
            }
        } catch (Exception e) {
            // Return default if error
        }
        return 0; // Default if not found
    }
    
    /**
     * Update the upload and download counts for a scroll
     */
    private void updateScrollCounts(String scrollId, long uploadCount, long downloadCount) {
        try {
            JSONObject updateData = new JSONObject();
            updateData.put("upload_count", uploadCount);
            updateData.put("download_count", downloadCount);
            
            Request updateRequest = new Request(Schema.SCROLLS.tableName())
                .recordId(scrollId)
                .data(updateData);
            
            internal.models.Database.getInstance().modify(updateRequest);
        } catch (Exception e) {
            System.err.println("Warning: Could not update scroll counts: " + e.getMessage());
        }
    }

    /**
     * Delete a specific scroll
     */
    private void deleteScroll(Scroll scroll) {
        System.out.println("\n========== Delete Scroll ==========");
        System.out.println("ID:    " + scroll.id().value());
        System.out.println("Title: " + scroll.title());
        System.out.println("Type:  " + scroll.type());
        System.out.println("Size:  " + scroll.sizeBytes() + " bytes");
        
        System.out.print("\nAre you sure you want to delete this scroll? (yes/no): ");
        String confirm = scanner.nextLine().trim().toLowerCase();
        
        if (!confirm.equals("yes") && !confirm.equals("y")) {
            System.out.println("Deletion cancelled.");
            return;
        }
        
        try {
            ScrollService scrollService = Bootstrap.scrollService();
            boolean success = scrollService.delete(scroll.id());
            
            if (success) {
                System.out.println("✓ Scroll deleted successfully!");
            } else {
                System.out.println("✗ Failed to delete scroll.");
            }
        } catch (Exception e) {
            System.out.println("✗ Error deleting scroll: " + e.getMessage());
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

