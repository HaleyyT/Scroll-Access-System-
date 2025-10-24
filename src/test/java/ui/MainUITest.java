package ui;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import internal.models.Database;
import internal.models.schemas.User;
import UI.AuthUI;
import UI.MainUI;

import org.junit.jupiter.api.*;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for MainUI
 * Tests main menu functionality including profile viewing and logout
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MainUITest {
    
    private static final String TEST_DB_NAME = "database";
    private File dbDir;
    
    private InputStream originalIn;
    private PrintStream originalOut;
    private ByteArrayOutputStream outputStream;
    
    private User testUser;
    private AuthUI mockAuthUI;
    
    @BeforeEach
    void setUp() {
        // Setup database
        dbDir = new File(TEST_DB_NAME);
        if (!dbDir.exists()) {
            dbDir.mkdir();
        }
        
        // Save original streams
        originalIn = System.in;
        originalOut = System.out;
        
        // Setup output capture
        outputStream = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outputStream));
        
        // Initialize database
        Database.getInstance();
        
        // Create test user
        testUser = new User(
            "testid123",
            "testuser",
            "test@example.com",
            "0412345678",
            "Test User",
            "user"
        );
        
        // Create mock AuthUI
        mockAuthUI = new AuthUI();
    }
    
    @AfterEach
    void tearDown() {
        // Restore original streams
        System.setIn(originalIn);
        System.setOut(originalOut);
        
        // Cleanup database
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
    }
    
    // ==================== Display Header Tests ====================
    
    @Test
    @Order(1)
    @DisplayName("Should display user name and type in header")
    void testDisplayHeader() {
        String input = "2\n";  // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Virtual Scroll Access System"));
        assertTrue(output.contains("VSAS"));
        assertTrue(output.contains("Test User"));
        assertTrue(output.contains("USER"));
    }
    
    @Test
    @Order(2)
    @DisplayName("Should display header with admin user type")
    void testDisplayHeaderWithAdmin() {
        User adminUser = new User(
            "admin1",
            "admin",
            "admin@example.com",
            "0412345678",
            "Admin User",
            "admin"
        );
        
        String input = "2\n";  // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Admin User"));
        assertTrue(output.contains("ADMIN"));
    }
    
    // ==================== Menu Navigation Tests ====================
    
    @Test
    @Order(3)
    @DisplayName("Should display main menu options")
    void testDisplayMenu() {
        String input = "2\n";  // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Main Menu"));
        assertTrue(output.contains("View Profile"));
        assertTrue(output.contains("Logout"));
    }
    
    @Test
    @Order(4)
    @DisplayName("Should handle invalid menu choice")
    void testInvalidMenuChoice() {
        String input = "invalid\n" +      // Invalid input
                      "5\n" +             // Out of range
                      "2\n";              // Valid logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid"));
    }
    
    @Test
    @Order(5)
    @DisplayName("Should handle menu choice at minimum boundary")
    void testMenuChoiceMinBoundary() {
        String input = "1\n" +              // View Profile (min valid)
                      "\n" +               // Press enter to continue
                      "2\n";               // Logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("User Profile") || output.contains("User ID"));
    }
    
    @Test
    @Order(6)
    @DisplayName("Should handle menu choice at maximum boundary")
    void testMenuChoiceMaxBoundary() {
        String input = "2\n";               // Logout (max valid)
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Logging out") || output.contains("Goodbye"));
    }
    
    // ==================== View Profile Tests ====================
    
    @Test
    @Order(7)
    @DisplayName("Should display complete user profile")
    void testViewProfile() {
        String input = "1\n" +              // View Profile
                      "\n" +               // Press enter to continue
                      "2\n";               // Logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("User Profile"));
        assertTrue(output.contains("testid123"));
        assertTrue(output.contains("testuser"));
        assertTrue(output.contains("Test User"));
        assertTrue(output.contains("test@example.com"));
        assertTrue(output.contains("0412345678"));
        assertTrue(output.contains("USER"));
    }
    
    @Test
    @Order(8)
    @DisplayName("Should display profile with all user fields")
    void testViewProfileAllFields() {
        User detailedUser = new User(
            "U12345",
            "detailed_user",
            "detailed@example.com",
            "+61 412 345 678",
            "Detailed User Name",
            "seller"
        );
        
        String input = "1\n" +              // View Profile
                      "\n" +               // Press enter
                      "2\n";               // Logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(detailedUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("U12345"));
        assertTrue(output.contains("detailed_user"));
        assertTrue(output.contains("detailed@example.com"));
        assertTrue(output.contains("+61 412 345 678"));
        assertTrue(output.contains("Detailed User Name"));
        assertTrue(output.contains("SELLER"));
    }
    
    @Test
    @Order(9)
    @DisplayName("Should return to menu after viewing profile")
    void testReturnToMenuAfterProfile() {
        String input = "1\n" +              // View Profile
                      "\n" +               // Press enter to continue
                      "2\n";               // Logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Press Enter to continue"));
        assertTrue(output.contains("Main Menu"));
    }
    
    // ==================== Logout Tests ====================
    
    @Test
    @Order(10)
    @DisplayName("Should handle logout correctly")
    void testLogout() {
        String input = "2\n";               // Logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Logging out"));
        assertTrue(output.contains("Goodbye"));
        assertTrue(output.contains("Test User"));
    }
    
    @Test
    @Order(11)
    @DisplayName("Should display goodbye message with user's name on logout")
    void testLogoutGoodbyeMessage() {
        String input = "2\n";
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Goodbye, Test User!"));
    }
    
    // ==================== getCurrentUser Tests ====================
    
    @Test
    @Order(12)
    @DisplayName("Should return current user")
    void testGetCurrentUser() {
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        
        User retrievedUser = mainUI.getCurrentUser();
        
        assertNotNull(retrievedUser);
        assertEquals("testid123", retrievedUser.getUserId());
        assertEquals("testuser", retrievedUser.getUsername());
        assertEquals("test@example.com", retrievedUser.getEmail());
        assertEquals("Test User", retrievedUser.getFullName());
        assertEquals("user", retrievedUser.getUserType());
    }
    
    // ==================== Integration Tests ====================
    
    @Test
    @Order(13)
    @DisplayName("Should handle multiple profile views before logout")
    void testMultipleProfileViews() {
        String input = "1\n" +              // View Profile
                      "\n" +               // Continue
                      "1\n" +              // View Profile again
                      "\n" +               // Continue
                      "2\n";               // Logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        // Profile should be displayed twice
        int profileCount = countOccurrences(output, "User Profile");
        assertTrue(profileCount >= 2);
    }
    
    @Test
    @Order(14)
    @DisplayName("Should handle rapid menu navigation")
    void testRapidMenuNavigation() {
        String input = "1\n\n" +            // View Profile + Continue
                      "1\n\n" +            // View Profile + Continue
                      "1\n\n" +            // View Profile + Continue
                      "2\n";               // Logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Logging out"));
    }
    
    // ==================== User Type Tests ====================
    
    @Test
    @Order(15)
    @DisplayName("Should display customer user type correctly")
    void testCustomerUserType() {
        User customerUser = new User(
            "cust1",
            "customer1",
            "customer@example.com",
            "0412345678",
            "Customer One",
            "customer"
        );
        
        String input = "2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(customerUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("CUSTOMER"));
    }
    
    @Test
    @Order(16)
    @DisplayName("Should display seller user type correctly")
    void testSellerUserType() {
        User sellerUser = new User(
            "sell1",
            "seller1",
            "seller@example.com",
            "0412345678",
            "Seller One",
            "seller"
        );
        
        String input = "2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(sellerUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("SELLER"));
    }
    
    // ==================== Edge Cases ====================
    
    @Test
    @Order(17)
    @DisplayName("Should handle user with special characters in name")
    void testSpecialCharactersInName() {
        User specialUser = new User(
            "spec1",
            "user@special",
            "special@example.com",
            "0412345678",
            "O'Brien-Smith Jr.",
            "user"
        );
        
        String input = "1\n" +
                      "\n" +
                      "2\n";
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(specialUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("O'Brien-Smith Jr."));
    }
    
    @Test
    @Order(18)
    @DisplayName("Should handle user with long name")
    void testLongUserName() {
        User longNameUser = new User(
            "long1",
            "verylongusernamethatgoesoneandone",
            "long@example.com",
            "0412345678",
            "Very Long Full Name That Goes On And On",
            "user"
        );
        
        String input = "2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(longNameUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Very Long Full Name That Goes On And On"));
    }
    
    @Test
    @Order(19)
    @DisplayName("Should handle empty input followed by valid choice")
    void testEmptyInputHandling() {
        String input = "\n" +               // Empty line
                      "abc\n" +            // Invalid
                      "2\n";               // Valid logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid") || output.contains("Logging out"));
    }
    
    @Test
    @Order(20)
    @DisplayName("Should handle negative menu choice")
    void testNegativeMenuChoice() {
        String input = "-1\n" +             // Negative number
                      "2\n";               // Valid logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid"));
    }
    
    @Test
    @Order(21)
    @DisplayName("Should handle zero menu choice")
    void testZeroMenuChoice() {
        String input = "0\n" +              // Zero
                      "2\n";               // Valid logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid"));
    }
    
    @Test
    @Order(22)
    @DisplayName("Should handle very large menu choice")
    void testVeryLargeMenuChoice() {
        String input = "999999\n" +         // Very large number
                      "2\n";               // Valid logout
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid"));
    }
    
    // ==================== Display Formatting Tests ====================
    
    @Test
    @Order(23)
    @DisplayName("Should display proper header formatting")
    void testHeaderFormatting() {
        String input = "2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("=========================================="));
        assertTrue(output.contains("------------------------------------------"));
    }
    
    @Test
    @Order(24)
    @DisplayName("Should display user info in formatted sections")
    void testProfileFormatting() {
        String input = "1\n\n2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("User ID:"));
        assertTrue(output.contains("Username:"));
        assertTrue(output.contains("Full Name:"));
        assertTrue(output.contains("Email:"));
        assertTrue(output.contains("Phone:"));
        assertTrue(output.contains("User Type:"));
    }
    
    @Test
    @Order(25)
    @DisplayName("Should maintain consistent header display across views")
    void testConsistentHeaderDisplay() {
        String input = "1\n\n1\n\n2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        int vsasCount = countOccurrences(output, "VSAS");
        assertTrue(vsasCount >= 2); // Should appear multiple times
    }

    // ==================== Admin Panel Tests ====================

    @Test
    @Order(26)
    @DisplayName("Admin panel should list all users")
    void testAdminListUsers() {
        // seed users
        auth.repository.UserRepository ur = new auth.repository.UserRepository();
        ur.saveUser(new User("100", "alice", "a@example.com", "0411111111", "Alice", "user"));
        ur.saveUser(new User("101", "bob", "b@example.com", "0411111112", "Bob", "user"));

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // Navigate: 3(Admin Panel) -> 1(List users) -> 6(Back) -> 2(Logout)
        String input = "3\n1\n6\n2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("alice"));
        assertTrue(out.contains("bob"));
    }

    @Test
    @Order(27)
    @DisplayName("Admin panel should add a user and set password")
    void testAdminAddUser() {
        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 3(Admin) -> 2(Add) -> fields -> 6(Back) -> 2(Logout)
        StringBuilder sb = new StringBuilder();
        sb.append("3\n");
        sb.append("2\n"); // Add user
        sb.append("\n");  // userId blank = auto
        sb.append("newuser\n");
        sb.append("newpass\n");
        sb.append("new@example.com\n");
        sb.append("0412000000\n");
        sb.append("New User\n");
        sb.append("user\n");
        sb.append("6\n");
        sb.append("2\n");

        System.setIn(new ByteArrayInputStream(sb.toString().getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        auth.repository.UserRepository ur = new auth.repository.UserRepository();
        User created = ur.findByUsername("newuser");
        assertNotNull(created, "User should be created");
        auth.repository.PasswordRepository pr = new auth.repository.PasswordRepository();
        assertTrue(pr.checkPassword(created.getUserId(), "newpass"), "Password should be set");
    }

    @Test
    @Order(28)
    @DisplayName("Admin panel should delete a user and password")
    void testAdminDeleteUser() {
        // create user
        auth.repository.UserRepository ur = new auth.repository.UserRepository();
        auth.repository.PasswordRepository pr = new auth.repository.PasswordRepository();
        User u = new User("555", "todelete", "d@example.com", "0412999999", "To Delete", "user");
        assertTrue(ur.saveUser(u));
        pr.savePassword("555", "pwd");

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 3(Admin) -> 3(Delete) -> 555 -> 6(Back) -> 2(Logout)
        String input = "3\n3\n555\n6\n2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        assertNull(ur.findById("555"));
        assertFalse(pr.checkPassword("555", "pwd"));
    }

    @Test
    @Order(29)
    @DisplayName("Admin panel should toggle user type")
    void testAdminToggleUserType() throws Exception {
        // create user
        auth.repository.UserRepository ur = new auth.repository.UserRepository();
        User u = new User("777", "toggleme", "t@example.com", "0412666666", "Toggle Me", "user");
        assertTrue(ur.saveUser(u));

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 3(Admin) -> 5(Toggle) -> id -> new type -> 6 -> 2
        String input = "3\n5\n777\nadmin\n6\n2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        // verify file updated
        File usersFile = new File(TEST_DB_NAME, Schema.USERS.tableName());
        try (FileReader r = new FileReader(usersFile)) {
            org.json.JSONObject all = new org.json.JSONObject(new org.json.JSONTokener(r));
            String t = all.getJSONObject("777").getString("user_type");
            assertEquals("admin", t);
        }
    }

    @Test
    @Order(30)
    @DisplayName("Admin panel should show scroll stats")
    void testAdminScrollStats() {
        // create a scroll via service
        bootstrap.Bootstrap.scrollService().upload("Doc1", "u1", "text/plain", "hi".getBytes());
        bootstrap.Bootstrap.scrollService().upload("PDF", "u2", "application/pdf", "xx".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 3(Admin) -> 4(Stats) -> 6 -> 2
        String input = "3\n4\n6\n2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll stats"));
        assertTrue(out.contains("Doc1") || out.contains("PDF"));
    }
    
    // ==================== Helper Methods ====================
    
    private void deleteDirectory(File directory) {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            directory.delete();
        }
    }
    
    private int countOccurrences(String text, String substring) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(substring, index)) != -1) {
            count++;
            index += substring.length();
        }
        return count;
    }
}

