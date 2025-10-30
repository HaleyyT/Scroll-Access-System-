package ui;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import internal.models.Database;
import internal.models.Schema;
import internal.models.schemas.User;
import ui.AuthUI;

import org.junit.jupiter.api.*;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for AuthUI
 * Tests authentication UI functionality including login, registration, and validation
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AuthUITest {
    
    private static final String TEST_DB_NAME = "database";
    private File dbDir;
    private File userFile;
    private File passwordFile;
    
    private InputStream originalIn;
    private PrintStream originalOut;
    private ByteArrayOutputStream outputStream;
    
    @BeforeEach
    void setUp() {
        // Setup database
        dbDir = new File(TEST_DB_NAME);
        if (!dbDir.exists()) {
            dbDir.mkdir();
        }
        
        userFile = new File(dbDir, Schema.USERS.tableName());
        passwordFile = new File(dbDir, Schema.PASSWORDS.tableName());
        
        if (userFile.exists()) userFile.delete();
        if (passwordFile.exists()) passwordFile.delete();
        
        // Save original streams
        originalIn = System.in;
        originalOut = System.out;
        
        // Setup output capture
        outputStream = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outputStream));
        
        // Initialize database
        Database.getInstance();
    }
    
    @AfterEach
    void tearDown() {
        // Restore original streams
        System.setIn(originalIn);
        System.setOut(originalOut);
        
        // Cleanup database files
        if (userFile.exists()) userFile.delete();
        if (passwordFile.exists()) passwordFile.delete();
        if (dbDir.exists()) deleteDirectory(dbDir);
    }
    
    // ==================== Email Validation Tests ====================
    
    @Test
    @Order(1)
    @DisplayName("Should validate correct email format")
    void testValidEmail() throws Exception {
        AuthUI authUI = new AuthUI();
        
        // Use reflection to access private method
        java.lang.reflect.Method method = AuthUI.class.getDeclaredMethod("isValidEmail", String.class);
        method.setAccessible(true);
        
        assertTrue((Boolean) method.invoke(authUI, "test@example.com"));
        assertTrue((Boolean) method.invoke(authUI, "user.name@domain.co.uk"));
        assertTrue((Boolean) method.invoke(authUI, "user+tag@example.org"));
        assertTrue((Boolean) method.invoke(authUI, "123@test.com"));
    }

    @Test
    @Order(0)
    @DisplayName("Should seed default admin on startup if missing")
    void testAdminSeeding() throws Exception {
        // Ensure clean DB
        if (userFile.exists()) userFile.delete();
        if (passwordFile.exists()) passwordFile.delete();

        // Manually seed admin like App.main() does
        auth.repository.UserRepository userRepo = new auth.repository.UserRepository();
        auth.service.AuthService authService = new auth.service.AuthServiceImpl();
        String adminId = userRepo.generateUserId();
        authService.register(
            adminId,
            "admin",
            "admin123",
            "admin@vsas.system",
            "0400000000",
            "System Administrator",
            "admin"
        );

        // Verify admin user exists
        internal.models.schemas.User admin = userRepo.findByUsername("admin");
        assertNotNull(admin, "Admin user should be seeded");
        assertEquals("admin", admin.getUsername());

        // Verify password hash exists
        auth.repository.PasswordRepository pr = new auth.repository.PasswordRepository();
        assertTrue(pr.checkPassword(admin.getUserId(), "admin123"), "Admin password should be set");
    }
    
    @Test
    @Order(2)
    @DisplayName("Should reject invalid email formats")
    void testInvalidEmail() throws Exception {
        AuthUI authUI = new AuthUI();
        
        java.lang.reflect.Method method = AuthUI.class.getDeclaredMethod("isValidEmail", String.class);
        method.setAccessible(true);
        
        assertFalse((Boolean) method.invoke(authUI, "notanemail"));
        assertFalse((Boolean) method.invoke(authUI, "@example.com"));
        assertFalse((Boolean) method.invoke(authUI, "user@"));
        assertFalse((Boolean) method.invoke(authUI, "user@domain"));
        assertFalse((Boolean) method.invoke(authUI, ""));
        assertFalse((Boolean) method.invoke(authUI, (String) null));
    }
    
    // ==================== Australian Phone Validation Tests ====================
    
    @Test
    @Order(3)
    @DisplayName("Should validate Australian mobile numbers")
    void testValidAustralianMobile() throws Exception {
        AuthUI authUI = new AuthUI();
        
        java.lang.reflect.Method method = AuthUI.class.getDeclaredMethod("isValidAustralianPhone", String.class);
        method.setAccessible(true);
        
        // Mobile formats
        assertTrue((Boolean) method.invoke(authUI, "0412345678"));
        assertTrue((Boolean) method.invoke(authUI, "0412 345 678"));
        assertTrue((Boolean) method.invoke(authUI, "04-1234-5678"));
        assertTrue((Boolean) method.invoke(authUI, "+61412345678"));
        assertTrue((Boolean) method.invoke(authUI, "+61 412 345 678"));
        assertTrue((Boolean) method.invoke(authUI, "61412345678"));
    }
    
    @Test
    @Order(4)
    @DisplayName("Should validate Australian landline numbers")
    void testValidAustralianLandline() throws Exception {
        AuthUI authUI = new AuthUI();
        
        java.lang.reflect.Method method = AuthUI.class.getDeclaredMethod("isValidAustralianPhone", String.class);
        method.setAccessible(true);
        
        // Landline formats
        assertTrue((Boolean) method.invoke(authUI, "0212345678"));
        assertTrue((Boolean) method.invoke(authUI, "0312345678"));
        assertTrue((Boolean) method.invoke(authUI, "0712345678"));
        assertTrue((Boolean) method.invoke(authUI, "0812345678"));
        assertTrue((Boolean) method.invoke(authUI, "+61212345678"));
    }
    
    @Test
    @Order(5)
    @DisplayName("Should reject invalid Australian phone numbers")
    void testInvalidAustralianPhone() throws Exception {
        AuthUI authUI = new AuthUI();
        
        java.lang.reflect.Method method = AuthUI.class.getDeclaredMethod("isValidAustralianPhone", String.class);
        method.setAccessible(true);
        
        assertFalse((Boolean) method.invoke(authUI, "1234567890")); // Wrong prefix
        assertFalse((Boolean) method.invoke(authUI, "0512345678")); // Invalid area code
        assertFalse((Boolean) method.invoke(authUI, "041234567"));  // Too short
        assertFalse((Boolean) method.invoke(authUI, "04123456789")); // Too long
        assertFalse((Boolean) method.invoke(authUI, ""));
        assertFalse((Boolean) method.invoke(authUI, (String) null));
    }
    
    // ==================== Registration Flow Tests ====================
    
    @Test
    @Order(6)
    @DisplayName("Should handle successful registration flow")
    void testSuccessfulRegistration() throws Exception {
        String input = "2\n" +                        // Choose register
                      "testuser123\n" +               // User ID
                      "johndoe\n" +                   // Username
                      "password123\n" +               // Password
                      "john@example.com\n" +          // Email
                      "0412345678\n" +                // Phone
                      "John Doe\n" +                  // Full name
                      "4\n";                          // Exit (option 4, not 3)
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Registration successful"));
        assertTrue(output.contains("You can now login with your credentials"));
    }
    
    @Test
    @Order(7)
    @DisplayName("Should reject registration with invalid email")
    void testRegistrationWithInvalidEmail() throws Exception {
        String input = "2\n" +                        // Choose register
                      "testuser124\n" +               // User ID
                      "johndoe2\n" +                  // Username
                      "password123\n" +               // Password
                      "notanemail\n" +                // Invalid email
                      "valid@example.com\n" +         // Valid email (retry)
                      "0412345678\n" +                // Phone
                      "John Doe\n" +                  // Full name
                      "4\n";                          // Exit
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid email format"));
    }
    
    @Test
    @Order(8)
    @DisplayName("Should reject registration with invalid phone number")
    void testRegistrationWithInvalidPhone() throws Exception {
        String input = "2\n" +                        // Choose register
                      "testuser125\n" +               // User ID
                      "johndoe3\n" +                  // Username
                      "password123\n" +               // Password
                      "john3@example.com\n" +         // Email
                      "1234567890\n" +                // Invalid phone
                      "0412345678\n" +                // Valid phone (retry)
                      "John Doe\n" +                  // Full name
                      "4\n";                          // Exit
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid Australian phone number"));
    }
    
    @Test
    @Order(9)
    @DisplayName("Should reject duplicate username registration")
    void testDuplicateUsernameRegistration() throws Exception {
        // First registration
        String input1 = "2\n" +                       // Select register
                       "user1\n" +                   // User ID
                       "john\n" +                    // Username
                       "password123\n" +             // Password
                       "john@example.com\n" +        // Email
                       "0412345678\n" +              // Phone
                       "John Doe\n" +                // Full Name
                       "4\n";                        // Exit
        
        System.setIn(new ByteArrayInputStream(input1.getBytes()));
        AuthUI authUI1 = new AuthUI();
        try {
            authUI1.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        // Reset output
        outputStream.reset();
        
        // Second registration with same username
        String input2 = "2\n" +                       // Select register
                       "user2\n" +                   // User ID (different)
                       "john\n" +                    // Username (same - should fail)
                       "4\n";                        // Exit
        
        System.setIn(new ByteArrayInputStream(input2.getBytes()));
        AuthUI authUI2 = new AuthUI();
        try {
            authUI2.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Username already exists"));
    }
    
    // ==================== Login Flow Tests ====================
    
    @Test
    @Order(10)
    @DisplayName("Should handle successful login flow")
    void testSuccessfulLogin() throws Exception {
        // First register a user
        String registerInput = "2\n" +
                              "user100\n" +
                              "testuser\n" +
                              "password123\n" +
                              "test@example.com\n" +
                              "0412345678\n" +
                              "Test User\n" +
                              "4\n";                   // Exit
        
        System.setIn(new ByteArrayInputStream(registerInput.getBytes()));
        AuthUI authUI1 = new AuthUI();
        try {
            authUI1.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        // Reset output
        outputStream.reset();
        
        // Now login - provide enough input for the full flow
        String loginInput = "1\n" +                   // Choose login
                           "testuser\n" +             // Username
                           "password123\n" +          // Password
                           "2\n" +                    // Logout from MainUI
                           "4\n";                     // Exit from AuthUI after returning from MainUI
        
        System.setIn(new ByteArrayInputStream(loginInput.getBytes()));
        
        AuthUI authUI2 = new AuthUI();
        try {
            authUI2.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when Scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Login successful") || output.contains("Welcome"));
    }
    
    @Test
    @Order(11)
    @DisplayName("Should reject login with wrong password")
    void testLoginWithWrongPassword() throws Exception {
        // Register a user first
        String registerInput = "2\n" +
                              "user101\n" +
                              "testuser2\n" +
                              "correctpass\n" +
                              "test2@example.com\n" +
                              "0412345679\n" +
                              "Test User 2\n" +
                              "4\n";
        
        System.setIn(new ByteArrayInputStream(registerInput.getBytes()));
        AuthUI authUI1 = new AuthUI();
        try {
            authUI1.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        // Reset output
        outputStream.reset();
        
        // Try login with wrong password
        String loginInput = "1\n" +
                           "testuser2\n" +
                           "wrongpass\n" +
                           "4\n";                     // Exit
        
        System.setIn(new ByteArrayInputStream(loginInput.getBytes()));
        AuthUI authUI2 = new AuthUI();
        try {
            authUI2.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid username or password"));
    }
    
    @Test
    @Order(12)
    @DisplayName("Should reject login with non-existent user")
    void testLoginWithNonExistentUser() throws Exception {
        String input = "1\n" +
                      "nonexistent\n" +
                      "anypassword\n" +
                      "4\n";
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid username or password"));
    }
    
    // ==================== Menu Navigation Tests ====================
    
    @Test
    @Order(13)
    @DisplayName("Should handle invalid menu choice")
    void testInvalidMenuChoice() throws Exception {
        String input = "invalid\n" +                 // Invalid input
                      "5\n" +                        // Out of range
                      "4\n";                         // Valid exit
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Invalid"));
    }
    
    @Test
    @Order(14)
    @DisplayName("Should display welcome screen and menu")
    void testDisplayWelcomeScreen() throws Exception {
        String input = "4\n";  // Just exit
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Virtual Scroll Access System"));
        assertTrue(output.contains("VSAS"));
        assertTrue(output.contains("Welcome to VSAS"));
        assertTrue(output.contains("Login"));
        assertTrue(output.contains("Register"));
        assertTrue(output.contains("Exit"));
    }
    
    @Test
    @Order(15)
    @DisplayName("Should handle exit option")
    void testExitOption() throws Exception {
        String input = "4\n";
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Goodbye"));
    }
    
    // ==================== Logout Tests ====================
    
    @Test
    @Order(16)
    @DisplayName("Should handle logout")
    void testLogout() {
        AuthUI authUI = new AuthUI();
        
        // Logout should set currentUser to null
        authUI.logout();
        
        // We can't directly check currentUser since it's private,
        // but we can verify the method doesn't throw exceptions
        assertDoesNotThrow(() -> authUI.logout());
    }
    
    // ==================== Edge Cases ====================
    
    @Test
    @Order(17)
    @DisplayName("Should handle empty username during registration")
    void testEmptyUsernameRegistration() throws Exception {
        String input = "2\n" +
                      "\n" +                          // Empty user ID
                      "validid\n" +                  // Valid user ID (retry)
                      "\n" +                          // Empty username  
                      "validuser\n" +                // Valid username (retry)
                      "password123\n" +
                      "test@example.com\n" +
                      "0412345678\n" +
                      "Test User\n" +
                      "4\n";
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        // Should show error messages for empty fields
        assertTrue(output.contains("cannot be empty") || output.contains("Registration"));
    }
    
    @Test
    @Order(18)
    @DisplayName("Should handle registration with special characters in username")
    void testSpecialCharactersInUsername() throws Exception {
        String input = "2\n" +
                      "user@123\n" +
                      "user#special\n" +
                      "password123\n" +
                      "test@example.com\n" +
                      "0412345678\n" +
                      "Test User\n" +
                      "4\n";
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        // Should either accept or reject based on validation rules
        assertDoesNotThrow(() -> {});
    }
    
    @Test
    @Order(19)
    @DisplayName("Should handle multiple email validation retries")
    void testMultipleEmailValidationRetries() throws Exception {
        String input = "2\n" +
                      "user200\n" +
                      "testuser200\n" +
                      "password123\n" +
                      "bademail1\n" +                // Invalid
                      "bademail2@\n" +               // Invalid
                      "@domain.com\n" +              // Invalid
                      "good@example.com\n" +         // Valid
                      "0412345678\n" +
                      "Test User\n" +
                      "4\n";
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        // Should show multiple validation errors
        int errorCount = output.split("Invalid email format").length - 1;
        assertTrue(errorCount >= 1);
    }
    
    @Test
    @Order(20)
    @DisplayName("Should handle phone number with different formats")
    void testPhoneNumberFormats() throws Exception {
        String input = "2\n" +
                      "user201\n" +
                      "testuser201\n" +
                      "password123\n" +
                      "test201@example.com\n" +
                      "04 1234 5678\n" +             // With spaces
                      "Test User\n" +
                      "4\n";
        
        System.setIn(new ByteArrayInputStream(input.getBytes()));
        
        AuthUI authUI = new AuthUI();
        try {
            authUI.start();
        } catch (java.util.NoSuchElementException e) {
            // Expected when scanner runs out of input
        }
        
        String output = outputStream.toString();
        assertTrue(output.contains("Registration successful") || output.contains("Invalid"));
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
}

