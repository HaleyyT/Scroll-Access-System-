package ui;

import internal.models.Database;
import internal.models.Schema;
import internal.models.schemas.User;
import internal.query.Request;
import internal.query.Response;
import scroll.service.ScrollService;
import scroll.model.ScrollId;
import bootstrap.Bootstrap;
import ui.AuthUI;
import ui.MainUI;
import org.json.JSONObject;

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
        String input = "8\n";  // Logout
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
        
        String input = "9\n" +  // Admin Panel option
                      "6\n" +   // Back from admin panel
                      "8\n";    // Logout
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
        String input = "8\n";  // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Main Menu"));
        assertTrue(output.contains("View Profile"));
        assertTrue(output.contains("Edit Profile"));
        assertTrue(output.contains("Logout"));
    }
    
    @Test
    @Order(4)
    @DisplayName("Should handle invalid menu choice")
    void testInvalidMenuChoice() {
        String input = "invalid\n" +      // Invalid input
                      "10\n" +            // Out of range
                      "8\n";              // Valid logout
        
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
                      "8\n";               // Logout
        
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
        String input = "8\n";               // Logout (max valid for regular user)
        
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
                      "8\n";               // Logout
        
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
                      "8\n";               // Logout
        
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
                      "8\n";               // Logout
        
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
        String input = "8\n";               // Logout
        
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
        String input = "8\n";  // Logout
        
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
                      "8\n";               // Logout
        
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
                      "8\n";               // Logout
        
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
        
        String input = "8\n";  // Logout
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
        
        String input = "8\n";  // Logout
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
                      "8\n";  // Logout
        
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
        
        String input = "8\n";  // Logout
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
                      "8\n";               // Valid logout
        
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
                      "8\n";               // Valid logout
        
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
                      "8\n";               // Valid logout
        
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
                      "8\n";               // Valid logout
        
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
        String input = "8\n";  // Logout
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
        String input = "1\n\n8\n";  // View Profile, Press Enter, Logout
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
        String input = "1\n\n1\n\n8\n";  // View Profile twice, then Logout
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
        // Navigate: 4(Admin Panel) -> 1(List users) -> 6(Back) -> 3(Logout)
        String input = "9\n1\n6\n8\n";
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
        // 9(Admin) -> 2(Add) -> fields -> 6(Back) -> 8(Logout)
        StringBuilder sb = new StringBuilder();
        sb.append("9\n");
        sb.append("2\n"); // Add user
        sb.append("\n");  // userId blank = auto
        sb.append("newuser\n");
        sb.append("newpass\n");
        sb.append("new@example.com\n");
        sb.append("0412000000\n");
        sb.append("New User\n");
        sb.append("user\n");
        sb.append("6\n");
        sb.append("8\n");  // Logout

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
        // 4(Admin) -> 3(Delete) -> 555 -> 6(Back) -> 3(Logout)
        String input = "9\n3\n555\n6\n8\n";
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
        // 4(Admin) -> 5(Toggle) -> id -> new type -> 6 -> 3
        String input = "9\n5\n777\nadmin\n6\n8\n";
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
    @DisplayName("Admin panel should show scroll stats with empty database")
    void testAdminScrollStatsEmpty() {
        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> Enter -> q(quit) -> 6(Back) -> 3(Logout)
        String input = "9\n4\n\n\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("No scrolls found") || out.contains("no scrolls"), "Should indicate no scrolls");
    }
    
    @Test
    @Order(31)
    @DisplayName("Admin panel should display single scroll with stats")
    void testAdminScrollStatsSingleScroll() {
        // Create a single scroll
        bootstrap.Bootstrap.scrollService().upload("Test Document", "user1", "text/plain", "Sample content".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Test Document"), "Should display scroll title");
        assertTrue(out.contains("user1"), "Should display owner");
        assertTrue(out.contains("Downloads"), "Should have Downloads column");
        assertTrue(out.contains("Uploads"), "Should have Uploads column");
        assertTrue(out.contains("Total Downloads:"), "Should show total downloads");
        assertTrue(out.contains("Total Uploads:"), "Should show total uploads");
    }
    
    @Test
    @Order(32)
    @DisplayName("Admin panel should handle multiple scrolls with pagination")
    void testAdminScrollStatsMultipleScrollsWithPagination() {
        // Create 12 scrolls (more than page size of 10)
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        for (int i = 1; i <= 12; i++) {
            svc.upload("Document " + i, "user" + (i % 3), "text/plain", ("Content " + i).getBytes());
        }

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> n(next) -> p(prev) -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\nn\np\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Document"), "Should display scroll titles");
        assertTrue(out.contains("page"), "Should show page information");
        assertTrue(out.contains("Showing"), "Should show pagination info");
    }
    
    @Test
    @Order(33)
    @DisplayName("Admin panel should filter scrolls by search keyword")
    void testAdminScrollStatsSearchKeyword() {
        // Create diverse scrolls
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        svc.upload("Java Programming Guide", "alice", "text/plain", "Java content".getBytes());
        svc.upload("Python Tutorial", "bob", "text/plain", "Python content".getBytes());
        svc.upload("Java Advanced Topics", "charlie", "application/pdf", "Advanced Java".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> "java" search -> blank filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\njava\n\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Java"), "Should display Java-related scrolls");
        // Should not show Python (filtered out)
        int javaCount = countOccurrences(out.toLowerCase(), "java");
        int pythonCount = countOccurrences(out.toLowerCase(), "python");
        assertTrue(javaCount > pythonCount, "Should show more Java references than Python");
    }
    
    @Test
    @Order(34)
    @DisplayName("Admin panel should filter scrolls by owner keyword")
    void testAdminScrollStatsSearchByOwner() {
        // Create scrolls with different owners
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        svc.upload("Doc1", "alice", "text/plain", "Content 1".getBytes());
        svc.upload("Doc2", "bob", "text/plain", "Content 2".getBytes());
        svc.upload("Doc3", "alice", "application/pdf", "Content 3".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> "alice" search -> blank filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\nalice\n\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("alice"), "Should display alice's scrolls");
        int aliceCount = countOccurrences(out.toLowerCase(), "alice");
        int bobCount = countOccurrences(out.toLowerCase(), "bob");
        assertTrue(aliceCount > bobCount, "Should show more alice references than bob");
    }
    
    @Test
    @Order(35)
    @DisplayName("Admin panel should filter scrolls by PDF type")
    void testAdminScrollStatsFilterByPDF() {
        // Create mixed type scrolls
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        svc.upload("Text Doc 1", "user1", "text/plain", "Text content".getBytes());
        svc.upload("PDF Doc 1", "user2", "application/pdf", "PDF content".getBytes());
        svc.upload("PDF Doc 2", "user3", "application/pdf", "PDF content 2".getBytes());
        svc.upload("Text Doc 2", "user4", "text/plain", "Text content 2".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> "pdf" filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\npdf\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("application/pdf") || out.contains("PDF"), "Should display PDF type");
        assertTrue(out.contains("PDF Doc"), "Should display PDF documents");
    }
    
    @Test
    @Order(36)
    @DisplayName("Admin panel should filter scrolls by text type")
    void testAdminScrollStatsFilterByText() {
        // Create mixed type scrolls
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        svc.upload("Text Doc 1", "user1", "text/plain", "Text content".getBytes());
        svc.upload("PDF Doc 1", "user2", "application/pdf", "PDF content".getBytes());
        svc.upload("Text Doc 2", "user3", "text/plain", "Text content 2".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> "text" filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\ntext\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("text/plain") || out.contains("Text"), "Should display text type");
        assertTrue(out.contains("Text Doc"), "Should display text documents");
    }
    
    @Test
    @Order(37)
    @DisplayName("Admin panel should handle combined search and filter")
    void testAdminScrollStatsCombinedSearchAndFilter() {
        // Create diverse scrolls
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        svc.upload("Java Guide", "alice", "text/plain", "Java text content".getBytes());
        svc.upload("Java Manual", "bob", "application/pdf", "Java PDF content".getBytes());
        svc.upload("Python Guide", "alice", "text/plain", "Python text content".getBytes());
        svc.upload("Ruby Guide", "charlie", "application/pdf", "Ruby PDF content".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> "java" search -> "pdf" filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\njava\npdf\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Java Manual"), "Should display Java PDF document");
        assertFalse(out.contains("Python Guide"), "Should not display Python text document");
    }
    
    @Test
    @Order(38)
    @DisplayName("Admin panel should show download and upload counts")
    void testAdminScrollStatsShowCounts() {
        // Create scroll and download it to increment counter
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        ScrollId id = svc.upload("Popular Document", "user1", "text/plain", "Popular content".getBytes());
        
        // Download the scroll multiple times to increment download count
        svc.download(id);
        svc.download(id);
        svc.download(id);

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Popular Document"), "Should display scroll title");
        assertTrue(out.contains("Downloads"), "Should have Downloads column");
        assertTrue(out.contains("Uploads"), "Should have Uploads column");
        assertTrue(out.contains("Total Downloads:"), "Should show total downloads");
        assertTrue(out.contains("Total Uploads:"), "Should show total uploads");
        // Check that download count is greater than 0
        assertTrue(out.contains("3") || out.contains("download"), "Should show download count");
    }
    
    @Test
    @Order(39)
    @DisplayName("Admin panel should handle navigation commands")
    void testAdminScrollStatsNavigationCommands() {
        // Create 15 scrolls to have multiple pages
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        for (int i = 1; i <= 15; i++) {
            svc.upload("Doc " + i, "user" + i, "text/plain", ("Content " + i).getBytes());
        }

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> n(next) -> n(next) -> p(prev) -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\nn\nn\np\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("page"), "Should show page information");
        assertTrue(out.contains("n (next page)") || out.contains("n: next"), "Should show navigation commands");
    }
    
    @Test
    @Order(40)
    @DisplayName("Admin panel should handle edge case - next page at last page")
    void testAdminScrollStatsNextAtLastPage() {
        // Create 5 scrolls (less than one full page)
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        for (int i = 1; i <= 5; i++) {
            svc.upload("Doc " + i, "user" + i, "text/plain", ("Content " + i).getBytes());
        }

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> n(next - should show already on last page) -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\nn\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Already on last page") || out.contains("last page"), "Should indicate already on last page");
    }
    
    @Test
    @Order(41)
    @DisplayName("Admin panel should handle edge case - previous page at first page")
    void testAdminScrollStatsPrevAtFirstPage() {
        // Create 15 scrolls
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        for (int i = 1; i <= 15; i++) {
            svc.upload("Doc " + i, "user" + i, "text/plain", ("Content " + i).getBytes());
        }

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> p(prev - should show already on first page) -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\np\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Already on first page") || out.contains("first page"), "Should indicate already on first page");
    }
    
    @Test
    @Order(42)
    @DisplayName("Admin panel should handle unknown command in scroll stats")
    void testAdminScrollStatsUnknownCommand() {
        // Create a few scrolls
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        svc.upload("Doc 1", "user1", "text/plain", "Content 1".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> x(invalid command) -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\nx\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Unknown command"), "Should show unknown command message");
    }
    
    @Test
    @Order(43)
    @DisplayName("Admin panel should handle no matching scrolls for filters")
    void testAdminScrollStatsNoMatchingScrolls() {
        // Create only text scrolls
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        svc.upload("Text Doc 1", "user1", "text/plain", "Text content".getBytes());
        svc.upload("Text Doc 2", "user2", "text/plain", "Text content 2".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> "nonexistent" search -> blank filter -> Enter -> 6(Back) -> 3(Logout)
        String input = "9\n4\nnonexistent\n\n\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("No scrolls match") || out.contains("no scrolls"), "Should indicate no matching scrolls");
    }
    
    @Test
    @Order(44)
    @DisplayName("Admin panel should display scroll stats table with proper formatting")
    void testAdminScrollStatsTableFormatting() {
        // Create scrolls with varied data
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        svc.upload("Short", "u1", "text/plain", "x".getBytes());
        svc.upload("Very Long Title That Should Be Truncated", "longusername", "application/pdf", "y".getBytes());

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("ID"), "Should have ID column header");
        assertTrue(out.contains("Title"), "Should have Title column header");
        assertTrue(out.contains("Owner"), "Should have Owner column header");
        assertTrue(out.contains("Type"), "Should have Type column header");
        assertTrue(out.contains("Downloads"), "Should have Downloads column header");
        assertTrue(out.contains("Uploads"), "Should have Uploads column header");
        assertTrue(out.contains("===") || out.contains("---"), "Should have table borders");
    }
    
    @Test
    @Order(45)
    @DisplayName("Admin panel should calculate total downloads and uploads correctly")
    void testAdminScrollStatsTotalCalculations() {
        // Create scrolls and download some
        ScrollService svc = bootstrap.Bootstrap.scrollService();
        ScrollId id1 = svc.upload("Doc 1", "user1", "text/plain", "Content 1".getBytes());
        ScrollId id2 = svc.upload("Doc 2", "user2", "application/pdf", "Content 2".getBytes());
        
        // Download to increment counters
        svc.download(id1);
        svc.download(id1);
        svc.download(id2);

        User adminUser = new User("admin1", "admin", "admin@example.com", "0412345678", "Admin User", "admin");
        // 4(Admin) -> 4(Stats) -> blank search -> blank filter -> q(quit) -> 6(Back) -> 2(Logout)
        String input = "9\n4\n\n\nq\n6\n8\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        MainUI mainUI = new MainUI(adminUser, mockAuthUI);
        mainUI.display();

        String out = outputStream.toString();
        assertTrue(out.contains("Scroll Statistics"), "Should show scroll statistics title");
        assertTrue(out.contains("Total Downloads:"), "Should show total downloads label");
        assertTrue(out.contains("Total Uploads:"), "Should show total uploads label");
        // Should show downloads (2 + 1 = 3) and uploads (2)
        assertTrue(out.contains("Total Downloads: 3"), "Should show correct total downloads");
        assertTrue(out.contains("Total Uploads: 2"), "Should show correct total uploads");
    }
    
    // ==================== Helper Methods ====================
    
    // ==================== Edit Profile Tests ====================
    
    @Test
    @Order(46)
    @DisplayName("Should successfully edit all profile fields")
    void testEditProfileAllFields() {
        // Register user first
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +           // Choose Edit Profile
                      "New Test User\n" + // New full name
                      "newemail@test.com\n" + // New email
                      "0487654321\n" +   // New phone
                      "yes\n" +          // Confirm changes
                      "\n" +             // Press enter to continue
                      "8\n";             // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit Profile"));
        assertTrue(output.contains("Profile updated successfully"));
        assertTrue(output.contains("Your changes are now active"));
    }
    
    @Test
    @Order(47)
    @DisplayName("Should keep current values when pressing Enter")
    void testEditProfileKeepCurrentValues() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +    // Choose Edit Profile
                      "\n" +      // Keep current full name
                      "\n" +      // Keep current email
                      "\n" +      // Keep current phone
                      "\n" +      // Press Enter to continue
                      "8\n";      // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit Profile"));
        assertTrue(output.contains("No changes made to profile"));
    }
    
    @Test
    @Order(48)
    @DisplayName("Should validate email format during edit")
    void testEditProfileInvalidEmailValidation() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +              // Choose Edit Profile
                      "\n" +                // Keep full name
                      "invalid-email\n" +   // Invalid email
                      "valid@test.com\n" +  // Valid email
                      "\n" +                // Keep phone
                      "yes\n" +             // Confirm
                      "\n" +                // Press enter
                      "8\n";                // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit Profile"));
        assertTrue(output.contains("Invalid email format"));
        assertTrue(output.contains("Profile updated successfully"));
    }
    
    @Test
    @Order(49)
    @DisplayName("Should validate phone number format during edit")
    void testEditProfileInvalidPhoneValidation() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +              // Choose Edit Profile
                      "\n" +                // Keep full name
                      "\n" +                // Keep email
                      "123\n" +             // Invalid phone
                      "0498765432\n" +      // Valid phone
                      "yes\n" +             // Confirm
                      "\n" +                // Press enter
                      "8\n";                // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit Profile"));
        assertTrue(output.contains("Invalid Australian phone number"));
        assertTrue(output.contains("Profile updated successfully"));
    }
    
    @Test
    @Order(50)
    @DisplayName("Should cancel profile edit when user declines confirmation")
    void testEditProfileCancelChanges() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +           // Choose Edit Profile
                      "Updated Name\n" + // New full name
                      "\n" +             // Keep email
                      "\n" +             // Keep phone
                      "no\n" +           // Don't confirm changes
                      "\n" +             // Press enter
                      "8\n";             // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit Profile"));
        assertTrue(output.contains("Profile update cancelled"));
    }
    
    @Test
    @Order(51)
    @DisplayName("Should display current profile values in edit screen")
    void testEditProfileDisplaysCurrentValues() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +    // Choose Edit Profile
                      "\n" +      // Keep full name
                      "\n" +      // Keep email
                      "\n" +      // Keep phone
                      "\n" +      // Press Enter to continue (no changes made message)
                      "8\n";      // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Current Information"));
        assertTrue(output.contains("Test User"));
        assertTrue(output.contains("test@example.com"));
        assertTrue(output.contains("0412345678"));
        assertTrue(output.contains("Username and User ID cannot be changed"));
    }
    
    @Test
    @Order(52)
    @DisplayName("Should update currentUser object after successful edit")
    void testEditProfileUpdatesCurrentUser() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +                    // Choose Edit Profile
                      "Changed Name\n" +          // New full name
                      "changed@test.com\n" +      // New email
                      "0411111111\n" +            // New phone
                      "yes\n" +                   // Confirm
                      "\n" +                      // Press enter
                      "1\n" +                     // View Profile
                      "\n" +                      // Press enter
                      "8\n";                      // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Profile updated successfully"));
        // Check that viewing profile shows new values
        int profileStart = output.indexOf("User Profile");
        int profileEnd = output.lastIndexOf("Press Enter to continue");
        String profileSection = output.substring(profileStart, profileEnd);
        assertTrue(profileSection.contains("Changed Name"));
        assertTrue(profileSection.contains("changed@test.com"));
        assertTrue(profileSection.contains("0411111111"));
    }
    
    @Test
    @Order(53)
    @DisplayName("Should accept various valid email formats")
    void testEditProfileValidEmailFormats() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +                      // Choose Edit Profile
                      "\n" +                        // Keep full name
                      "test.user+tag@example.co.uk\n" + // Valid complex email
                      "\n" +                        // Keep phone
                      "yes\n" +                     // Confirm
                      "\n" +                        // Press enter
                      "8\n";                        // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Profile updated successfully"));
    }
    
    @Test
    @Order(54)
    @DisplayName("Should accept various valid Australian phone formats")
    void testEditProfileValidPhoneFormats() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +           // Choose Edit Profile
                      "\n" +             // Keep full name
                      "\n" +             // Keep email
                      "+61412345678\n" + // Valid phone with country code
                      "yes\n" +          // Confirm
                      "\n" +             // Press enter
                      "8\n";             // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Profile updated successfully"));
    }
    
    @Test
    @Order(55)
    @DisplayName("Should handle edit profile with special characters in name")
    void testEditProfileSpecialCharactersInName() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +              // Choose Edit Profile
                      "O'Brien-Smith\n" +   // Name with special chars
                      "\n" +                // Keep email
                      "\n" +                // Keep phone
                      "yes\n" +             // Confirm
                      "\n" +                // Press enter
                      "8\n";                // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Profile updated successfully"));
    }
    
    @Test
    @Order(56)
    @DisplayName("Should show confirmation prompt with all changes")
    void testEditProfileShowsConfirmation() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +              // Choose Edit Profile
                      "New Name\n" +        // New full name
                      "new@test.com\n" +    // New email
                      "0422222222\n" +      // New phone
                      "yes\n" +             // Confirm
                      "\n" +                // Press enter
                      "8\n";                // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Confirm Changes"));
        assertTrue(output.contains("New Name"));
        assertTrue(output.contains("new@test.com"));
        assertTrue(output.contains("0422222222"));
        assertTrue(output.contains("Save changes?"));
    }
    
    @Test
    @Order(57)
    @DisplayName("Should handle landline phone numbers")
    void testEditProfileWithLandlineNumber() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +           // Choose Edit Profile
                      "\n" +             // Keep full name
                      "\n" +             // Keep email
                      "0298765432\n" +   // Sydney landline
                      "yes\n" +          // Confirm
                      "\n" +             // Press enter
                      "8\n";             // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Profile updated successfully"));
    }
    
    @Test
    @Order(58)
    @DisplayName("Should preserve username and user ID during edit")
    void testEditProfilePreservesUsernameAndId() {
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        userRepo.saveUser(testUser);
        
        String input = "2\n" +              // Choose Edit Profile
                      "Different Name\n" +  // Change name
                      "diff@test.com\n" +   // Change email
                      "0433333333\n" +      // Change phone
                      "yes\n" +             // Confirm
                      "\n" +                // Press enter
                      "1\n" +               // View profile
                      "\n" +                // Press enter
                      "8\n";                // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        // Check that username and ID are unchanged in profile view
        assertTrue(output.contains("testuser"));
        assertTrue(output.contains("testid123"));
        assertTrue(output.contains("Different Name"));
    }

    // ==================== Scroll Management Tests ====================
    
    @Test
    @Order(59)
    @DisplayName("Should handle upload scroll with direct text input")
    void testUploadScrollDirectText() {
        String input = "4\n" +           // Choose Upload Scroll
                      "Test Scroll\n" +  // Title
                      "1\n" +            // Text type
                      "1\n" +            // Direct input
                      "Hello World\n" +  // Content
                      "END\n" +          // End content
                      "\n" +             // Continue
                      "8\n";             // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Upload Scroll"));
        assertTrue(output.contains("Scroll uploaded successfully"));
    }
    
    @Test
    @Order(60)
    @DisplayName("Should reject upload with empty title")
    void testUploadScrollEmptyTitle() {
        String input = "4\n" +    // Choose Upload Scroll
                      "\n" +      // Empty title
                      "\n" +      // Continue
                      "8\n";      // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Title cannot be empty"));
    }
    
    @Test
    @Order(61)
    @DisplayName("Should reject upload with invalid content type choice")
    void testUploadScrollInvalidType() {
        String input = "4\n" +           // Choose Upload Scroll
                      "Test Scroll\n" +  // Title
                      "3\n" +            // Invalid type choice
                      "\n" +             // Continue
                      "8\n";             // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid content type choice"));
    }
    
    @Test
    @Order(62)
    @DisplayName("Should reject direct input for PDF type")
    void testUploadScrollDirectInputForPDF() {
        String input = "4\n" +           // Choose Upload Scroll
                      "Test PDF\n" +     // Title
                      "2\n" +            // PDF type
                      "1\n" +            // Direct input (invalid for PDF)
                      "\n" +             // Continue
                      "8\n";             // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Direct input is only available for text content"));
    }
    
    @Test
    @Order(63)
    @DisplayName("Should handle upload from non-existent file")
    void testUploadScrollNonExistentFile() {
        String input = "4\n" +                    // Choose Upload Scroll
                      "Test Scroll\n" +           // Title
                      "1\n" +                     // Text type
                      "2\n" +                     // Upload from file
                      "nonexistent_file.txt\n" +  // Non-existent file
                      "\n" +                      // Continue
                      "8\n";                      // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("File not found"));
    }
    
    @Test
    @Order(64)
    @DisplayName("Should display view my scrolls when user has no scrolls")
    void testViewMyScrollsEmpty() {
        String input = "6\n" +   // View My Scrolls
                      "\n" +     // Continue
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("My Scrolls"));
        assertTrue(output.contains("You have not uploaded any scrolls yet"));
    }
    
    @Test
    @Order(65)
    @DisplayName("Should display user's scrolls in view my scrolls")
    void testViewMyScrollsWithScrolls() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "My Test Scroll", 
            testUser.getUserId(), 
            "text/plain", 
            "Test content".getBytes()
        );
        
        String input = "6\n" +   // View My Scrolls
                      "\n" +     // Continue
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("My Scrolls"));
        assertTrue(output.contains("My Test Scroll"));
        assertTrue(output.contains("Total: 1 scroll(s)"));
    }
    
    @Test
    @Order(66)
    @DisplayName("Should handle download scroll with empty database")
    void testDownloadScrollEmpty() {
        String input = "5\n" +   // Download Scroll
                      "\n" +     // Continue
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Download Scroll"));
        assertTrue(output.contains("No scrolls available to download"));
    }
    
    @Test
    @Order(67)
    @DisplayName("Should display scrolls in download menu")
    void testDownloadScrollWithScrolls() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Downloadable Scroll", 
            testUser.getUserId(), 
            "text/plain", 
            "Download me".getBytes()
        );
        
        String input = "5\n" +   // Download Scroll
                      "q\n" +    // Quit
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Download Scroll"));
        assertTrue(output.contains("Downloadable Scroll"));
        assertTrue(output.contains("download <number>"));
    }
    
    @Test
    @Order(68)
    @DisplayName("Should handle pagination in download scroll")
    void testDownloadScrollPagination() throws Exception {
        // Upload multiple scrolls
        for (int i = 1; i <= 12; i++) {
            bootstrap.Bootstrap.scrollService().upload(
                "Scroll " + i, 
                testUser.getUserId(), 
                "text/plain", 
                ("Content " + i).getBytes()
            );
        }
        
        String input = "5\n" +   // Download Scroll
                      "n\n" +    // Next page
                      "p\n" +    // Previous page
                      "q\n" +    // Quit
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("page 1 of 2") || output.contains("page 2 of 2"));
    }
    
    @Test
    @Order(69)
    @DisplayName("Should handle edit/delete menu with no scrolls")
    void testEditDeleteScrollsEmpty() {
        String input = "7\n" +   // Edit/Delete My Scrolls
                      "\n" +     // Continue
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit/Delete My Scrolls"));
        assertTrue(output.contains("You have not uploaded any scrolls yet"));
    }
    
    @Test
    @Order(70)
    @DisplayName("Should display scrolls in edit/delete menu")
    void testEditDeleteScrollsWithScrolls() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Editable Scroll", 
            testUser.getUserId(), 
            "text/plain", 
            "Edit me".getBytes()
        );
        
        String input = "7\n" +   // Edit/Delete My Scrolls
                      "q\n" +    // Quit
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit/Delete My Scrolls"));
        assertTrue(output.contains("Editable Scroll"));
        assertTrue(output.contains("edit <number>"));
        assertTrue(output.contains("delete <number>"));
    }
    
    @Test
    @Order(71)
    @DisplayName("Should handle delete scroll with confirmation")
    void testDeleteScrollWithConfirmation() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Delete Me", 
            testUser.getUserId(), 
            "text/plain", 
            "To be deleted".getBytes()
        );
        
        String input = "7\n" +      // Edit/Delete My Scrolls
                      "delete 1\n" + // Delete first scroll
                      "yes\n" +      // Confirm deletion
                      "\n" +         // Continue
                      "8\n";         // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Delete Scroll"));
        assertTrue(output.contains("Scroll deleted successfully"));
    }
    
    @Test
    @Order(72)
    @DisplayName("Should handle cancel delete scroll")
    void testCancelDeleteScroll() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Keep Me", 
            testUser.getUserId(), 
            "text/plain", 
            "Keep this".getBytes()
        );
        
        String input = "7\n" +      // Edit/Delete My Scrolls
                      "delete 1\n" + // Delete first scroll
                      "no\n" +       // Cancel deletion
                      "\n" +         // Continue
                      "q\n" +        // Quit
                      "8\n";         // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Deletion cancelled"));
    }
    
    @Test
    @Order(73)
    @DisplayName("Should handle edit scroll title")
    void testEditScrollTitle() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Old Title", 
            testUser.getUserId(), 
            "text/plain", 
            "Content".getBytes()
        );
        
        String input = "7\n" +       // Edit/Delete My Scrolls
                      "edit 1\n" +    // Edit first scroll
                      "1\n" +         // Change title
                      "New Title\n" + // New title
                      "\n" +          // Continue
                      "q\n" +         // Quit
                      "8\n";          // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit Scroll"));
        assertTrue(output.contains("Title updated successfully"));
    }
    
    @Test
    @Order(74)
    @DisplayName("Should reject edit scroll with empty title")
    void testEditScrollEmptyTitle() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Original Title", 
            testUser.getUserId(), 
            "text/plain", 
            "Content".getBytes()
        );
        
        String input = "7\n" +    // Edit/Delete My Scrolls
                      "edit 1\n" + // Edit first scroll
                      "1\n" +      // Change title
                      "\n" +       // Empty title
                      "\n" +       // Continue
                      "q\n" +      // Quit
                      "8\n";       // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Title cannot be empty"));
    }
    
    @Test
    @Order(75)
    @DisplayName("Should handle edit scroll type")
    void testEditScrollType() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Type Change", 
            testUser.getUserId(), 
            "text/plain", 
            "Content".getBytes()
        );
        
        String input = "7\n" +    // Edit/Delete My Scrolls
                      "edit 1\n" + // Edit first scroll
                      "2\n" +      // Change type
                      "2\n" +      // PDF type
                      "\n" +       // Continue
                      "q\n" +      // Quit
                      "8\n";       // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Type updated successfully"));
    }
    
    @Test
    @Order(76)
    @DisplayName("Should handle cancel edit scroll")
    void testCancelEditScroll() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "No Change", 
            testUser.getUserId(), 
            "text/plain", 
            "Content".getBytes()
        );
        
        String input = "7\n" +    // Edit/Delete My Scrolls
                      "edit 1\n" + // Edit first scroll
                      "4\n" +      // Cancel
                      "\n" +       // Continue
                      "q\n" +      // Quit
                      "8\n";       // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Edit cancelled"));
    }
    
    @Test
    @Order(77)
    @DisplayName("Should handle invalid scroll number in edit/delete")
    void testInvalidScrollNumberEditDelete() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Only One", 
            testUser.getUserId(), 
            "text/plain", 
            "Content".getBytes()
        );
        
        String input = "7\n" +      // Edit/Delete My Scrolls
                      "delete 99\n" + // Invalid number
                      "q\n" +        // Quit
                      "8\n";         // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid scroll number"));
    }
    
    @Test
    @Order(78)
    @DisplayName("Should handle pagination in edit/delete scrolls")
    void testEditDeleteScrollsPagination() throws Exception {
        // Upload multiple scrolls
        for (int i = 1; i <= 12; i++) {
            bootstrap.Bootstrap.scrollService().upload(
                "Edit Scroll " + i, 
                testUser.getUserId(), 
                "text/plain", 
                ("Content " + i).getBytes()
            );
        }
        
        String input = "7\n" +   // Edit/Delete My Scrolls
                      "n\n" +    // Next page
                      "p\n" +    // Previous page
                      "q\n" +    // Quit
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("page") && (output.contains("of 2") || output.contains("of 1")));
    }
    
    @Test
    @Order(79)
    @DisplayName("Should handle browse all scrolls menu")
    void testBrowseAllScrolls() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Browse Me", 
            testUser.getUserId(), 
            "text/plain", 
            "Browse content".getBytes()
        );
        
        String input = "3\n" +     // Browse All Scrolls
                      "\n" +       // Blank search
                      "\n" +       // Blank type filter
                      "q\n" +      // Quit
                      "\n" +       // Continue
                      "8\n";       // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Browse All Scrolls"));
    }
    
    @Test
    @Order(80)
    @DisplayName("Should handle edit content with direct input")
    void testEditScrollContentDirectInput() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Edit Content", 
            testUser.getUserId(), 
            "text/plain", 
            "Old content".getBytes()
        );
        
        String input = "7\n" +          // Edit/Delete My Scrolls
                      "edit 1\n" +       // Edit first scroll
                      "3\n" +            // Replace content
                      "1\n" +            // Direct input
                      "New content\n" +  // Content
                      "END\n" +          // End content
                      "\n" +             // Continue
                      "q\n" +            // Quit
                      "8\n";             // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Content updated successfully"));
    }
    
    @Test
    @Order(81)
    @DisplayName("Should reject direct input for non-text scroll in edit")
    void testEditScrollContentDirectInputForPDF() throws Exception {
        // Upload a PDF scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "PDF Scroll", 
            testUser.getUserId(), 
            "application/pdf", 
            "PDF content".getBytes()
        );
        
        String input = "7\n" +    // Edit/Delete My Scrolls
                      "edit 1\n" + // Edit first scroll
                      "3\n" +      // Replace content
                      "1\n" +      // Direct input (invalid for PDF)
                      "\n" +       // Continue
                      "q\n" +      // Quit
                      "8\n";       // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Direct input is only available for text content"));
    }
    
    @Test
    @Order(82)
    @DisplayName("Should handle unknown command in edit/delete menu")
    void testEditDeleteUnknownCommand() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Command Test", 
            testUser.getUserId(), 
            "text/plain", 
            "Content".getBytes()
        );
        
        String input = "7\n" +      // Edit/Delete My Scrolls
                      "invalid\n" +  // Unknown command
                      "q\n" +        // Quit
                      "8\n";         // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Unknown command"));
    }
    
    @Test
    @Order(83)
    @DisplayName("Should handle invalid number format in edit command")
    void testEditDeleteInvalidNumberFormat() throws Exception {
        // Upload a scroll first
        bootstrap.Bootstrap.scrollService().upload(
            "Number Test", 
            testUser.getUserId(), 
            "text/plain", 
            "Content".getBytes()
        );
        
        String input = "7\n" +        // Edit/Delete My Scrolls
                      "edit abc\n" +   // Invalid number
                      "q\n" +          // Quit
                      "8\n";           // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid number format"));
    }
    
    @Test
    @Order(84)
    @DisplayName("Should only show user's own scrolls in view my scrolls")
    void testViewMyScrollsOnlyOwnScrolls() throws Exception {
        // Upload scroll from test user
        bootstrap.Bootstrap.scrollService().upload(
            "My Scroll", 
            testUser.getUserId(), 
            "text/plain", 
            "My content".getBytes()
        );
        
        // Upload scroll from different user
        bootstrap.Bootstrap.scrollService().upload(
            "Other Scroll", 
            "otheruser", 
            "text/plain", 
            "Other content".getBytes()
        );
        
        String input = "6\n" +   // View My Scrolls
                      "\n" +     // Continue
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("My Scroll"));
        assertFalse(output.contains("Other Scroll"));
        assertTrue(output.contains("Total: 1 scroll(s)"));
    }
    
    @Test
    @Order(85)
    @DisplayName("Should only allow editing own scrolls")
    void testEditDeleteOnlyOwnScrolls() throws Exception {
        // Upload scroll from test user
        bootstrap.Bootstrap.scrollService().upload(
            "My Scroll", 
            testUser.getUserId(), 
            "text/plain", 
            "My content".getBytes()
        );
        
        // Upload scroll from different user
        bootstrap.Bootstrap.scrollService().upload(
            "Other Scroll", 
            "otheruser", 
            "text/plain", 
            "Other content".getBytes()
        );
        
        String input = "7\n" +   // Edit/Delete My Scrolls
                      "q\n" +    // Quit
                      "8\n";     // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        String output = outputStream.toString();
        assertTrue(output.contains("My Scroll"));
        assertFalse(output.contains("Other Scroll"));
    }
    
    @Test
    @Order(86)
    @DisplayName("Should increment upload counter when scroll is edited")
    void testEditScrollIncrementsUploadCounter() throws Exception {
        // Create a scroll with initial upload_count = 1
        ScrollService scrollService = Bootstrap.scrollService();
        ScrollId scrollId = scrollService.upload("Test Scroll", testUser.getUserId(), "text/plain", "Original content".getBytes());
        
        // Verify initial upload count is 1
        Request readRequest = new Request(Schema.SCROLLS.tableName());
        Response readResponse = internal.models.Database.getInstance().read(readRequest);
        JSONObject scrolls = (JSONObject) readResponse.getData();
        JSONObject scroll = scrolls.getJSONObject(scrollId.value());
        assertEquals(1, scroll.getLong("upload_count"));
        
        // Edit the scroll (change title)
        String input = "1\n" +     // Choose view profile (to get to menu)
                      "\n" +       // Press enter to continue
                      "7\n" +      // Choose edit/delete my scrolls
                      "edit 1\n" + // Edit scroll 1
                      "1\n" +      // Change title
                      "Updated Title\n" + // New title
                      "\n" +       // Press enter to continue
                      "q\n" +      // Quit edit menu
                      "8\n";       // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        // Verify upload count is now 2
        readResponse = internal.models.Database.getInstance().read(readRequest);
        scrolls = (JSONObject) readResponse.getData();
        
        // Find the scroll (it has a new ID after edit)
        boolean foundScrollWithCount2 = false;
        for (String id : scrolls.keySet()) {
            JSONObject s = scrolls.getJSONObject(id);
            if (s.optString("title", "").equals("Updated Title") && 
                s.optString("user_id", "").equals(testUser.getUserId())) {
                assertEquals(2, s.getLong("upload_count"), "Upload count should be 2 after edit");
                foundScrollWithCount2 = true;
                break;
            }
        }
        assertTrue(foundScrollWithCount2, "Should find scroll with upload_count = 2");
    }
    
    @Test
    @Order(87)
    @DisplayName("Should preserve download counter when scroll is edited")
    void testEditScrollPreservesDownloadCounter() throws Exception {
        // Create a scroll
        ScrollService scrollService = Bootstrap.scrollService();
        ScrollId scrollId = scrollService.upload("Test Scroll", testUser.getUserId(), "text/plain", "Original content".getBytes());
        
        // Download it a few times to increment download counter
        scrollService.download(scrollId);
        scrollService.download(scrollId);
        scrollService.download(scrollId);
        
        // Verify download count is 3
        Request readRequest = new Request(Schema.SCROLLS.tableName());
        Response readResponse = internal.models.Database.getInstance().read(readRequest);
        JSONObject scrolls = (JSONObject) readResponse.getData();
        JSONObject scroll = scrolls.getJSONObject(scrollId.value());
        assertEquals(3, scroll.getLong("download_count"), "Download count should be 3 after 3 downloads");
        
        // Edit the scroll (change title)
        String input = "1\n" +     // Choose view profile (to get to menu)
                      "\n" +       // Press enter to continue
                      "7\n" +      // Choose edit/delete my scrolls
                      "edit 1\n" + // Edit scroll 1
                      "1\n" +      // Change title
                      "Edited Title\n" + // New title
                      "\n" +       // Press enter to continue
                      "q\n" +      // Quit edit menu
                      "8\n";       // Logout
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        MainUI mainUI = new MainUI(testUser, mockAuthUI);
        mainUI.display();
        
        // Verify download count is still 3 after edit
        readResponse = internal.models.Database.getInstance().read(readRequest);
        scrolls = (JSONObject) readResponse.getData();
        
        // Find the edited scroll
        boolean foundScrollWithDownloadCount3 = false;
        for (String id : scrolls.keySet()) {
            JSONObject s = scrolls.getJSONObject(id);
            if (s.optString("title", "").equals("Edited Title") && 
                s.optString("user_id", "").equals(testUser.getUserId())) {
                assertEquals(3, s.getLong("download_count"), "Download count should be preserved at 3 after edit");
                assertEquals(2, s.getLong("upload_count"), "Upload count should be 2 after edit");
                foundScrollWithDownloadCount3 = true;
                break;
            }
        }
        assertTrue(foundScrollWithDownloadCount3, "Should find scroll with preserved download_count = 3");
    }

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

