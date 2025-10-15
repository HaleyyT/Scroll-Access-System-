package auth.service;

import auth.model.AuthResult;
import internal.models.Schema;
import internal.models.schemas.User;

import org.junit.jupiter.api.*;
import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for AuthServiceImpl
 * Tests user registration and login functionality
 * Uses integration-style testing with real repositories
 */
public class AuthServiceImplTest {
    
    private static final String TEST_DB_NAME = "database";
    private AuthServiceImpl authService;
    private File dbDir;
    private File userFile;
    private File passwordFile;
    
    @BeforeEach
    void setUp() {
        // Create database directory structure for testing
        dbDir = new File(TEST_DB_NAME);
        if (!dbDir.exists()) {
            dbDir.mkdir();
        }
        
        userFile = new File(dbDir, Schema.USERS.tableName());
        passwordFile = new File(dbDir, Schema.PASSWORDS.tableName());
        
        // Delete files if they exist from previous test
        if (userFile.exists()) {
            userFile.delete();
        }
        if (passwordFile.exists()) {
            passwordFile.delete();
        }
        
        authService = new AuthServiceImpl();
    }
    
    @AfterEach
    void tearDown() {
        // Clean up test files
        if (userFile.exists()) {
            userFile.delete();
        }
        if (passwordFile.exists()) {
            passwordFile.delete();
        }
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
    }
    
    // ==================== REGISTER TESTS ====================
    
    /**
     * Helper method to generate test parameters with counter
     */
    private int testUserCounter = 1;
    
    private String getTestUserId() {
        return "TESTUSER" + (testUserCounter++);
    }
    
    /**
     * Test Case 1: Register with null userId
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Register should fail with null userId")
    void testRegisterNullUserId() {
        AuthResult result = authService.register(null, "testuser", "password123", 
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertFalse(result.isSuccess(), "Registration should fail");
        assertEquals("User ID cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 1b: Register with null username
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Register should fail with null username")
    void testRegisterNullUsername() {
        AuthResult result = authService.register("USER001", null, "password123",
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertFalse(result.isSuccess(), "Registration should fail");
        assertEquals("Username cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 2: Register with empty username
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Register should fail with empty username")
    void testRegisterEmptyUsername() {
        AuthResult result = authService.register(getTestUserId(), "", "password123",
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertFalse(result.isSuccess(), "Registration should fail");
        assertEquals("Username cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 3: Register with whitespace-only username
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Register should fail with whitespace-only username")
    void testRegisterWhitespaceUsername() {
        AuthResult result = authService.register(getTestUserId(), "   ", "password123",
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertFalse(result.isSuccess(), "Registration should fail");
        assertEquals("Username cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 4: Register with null password
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Register should fail with null password")
    void testRegisterNullPassword() {
        AuthResult result = authService.register(getTestUserId(), "testuser", null,
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertFalse(result.isSuccess(), "Registration should fail");
        assertEquals("Password cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 5: Register with empty password
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Register should fail with empty password")
    void testRegisterEmptyPassword() {
        AuthResult result = authService.register(getTestUserId(), "testuser", "",
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertFalse(result.isSuccess(), "Registration should fail");
        assertEquals("Password cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 6: Register with whitespace-only password
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Register should fail with whitespace-only password")
    void testRegisterWhitespacePassword() {
        AuthResult result = authService.register(getTestUserId(), "testuser", "   ",
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertFalse(result.isSuccess(), "Registration should fail");
        assertEquals("Password cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 7: Successful user registration
     * Expected: Should create user with provided ID and save credentials
     */
    @Test
    @DisplayName("Register should succeed with valid credentials")
    void testRegisterSuccess() {
        String userId = getTestUserId();
        String username = "testuser";
        String password = "password123";
        
        AuthResult result = authService.register(userId, username, password,
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(result.isSuccess(), "Registration should succeed");
        assertEquals("Registration successful", result.getMessage());
        assertNotNull(result.getUser(), "User should not be null");
        assertEquals(username, result.getUser().getUsername(), "Username should match");
        assertEquals(userId, result.getUser().getUserId(), "User ID should match");
    }
    
    /**
     * Test Case 8: Register duplicate username
     * Expected: Should return failure when username already exists
     */
    @Test
    @DisplayName("Register should fail with duplicate username")
    void testRegisterDuplicateUsername() {
        String username = "testuser";
        String password1 = "password123";
        String password2 = "differentPassword";
        
        AuthResult result1 = authService.register(getTestUserId(), username, password1,
                                                   "test1@example.com", "1111111111", "Test User 1", "customer");
        assertTrue(result1.isSuccess(), "First registration should succeed");
        
        AuthResult result2 = authService.register(getTestUserId(), username, password2,
                                                   "test2@example.com", "2222222222", "Test User 2", "customer");
        assertFalse(result2.isSuccess(), "Second registration should fail");
        assertEquals("Username already exists", result2.getMessage());
        assertNull(result2.getUser(), "User should be null on duplicate");
    }
    
    /**
     * Test Case 9: Register multiple users successfully
     * Expected: All users should be registered with unique IDs
     */
    @Test
    @DisplayName("Register should handle multiple users")
    void testRegisterMultipleUsers() {
        AuthResult result1 = authService.register(getTestUserId(), "alice", "password1",
                                                   "alice@example.com", "1111111111", "Alice", "customer");
        AuthResult result2 = authService.register(getTestUserId(), "bob", "password2",
                                                   "bob@example.com", "2222222222", "Bob", "customer");
        AuthResult result3 = authService.register(getTestUserId(), "charlie", "password3",
                                                   "charlie@example.com", "3333333333", "Charlie", "customer");
        
        assertTrue(result1.isSuccess(), "Alice should register successfully");
        assertTrue(result2.isSuccess(), "Bob should register successfully");
        assertTrue(result3.isSuccess(), "Charlie should register successfully");
        
        assertNotEquals(result1.getUser().getUserId(), result2.getUser().getUserId(), 
                       "User IDs should be unique");
        assertNotEquals(result2.getUser().getUserId(), result3.getUser().getUserId(), 
                       "User IDs should be unique");
    }
    
    /**
     * Test Case 10: Register with special characters in username
     * Expected: Should handle special characters correctly
     */
    @Test
    @DisplayName("Register should handle special characters in username")
    void testRegisterSpecialCharactersUsername() {
        String username = "user@test#123!";
        String password = "password123";
        
        AuthResult result = authService.register(getTestUserId(), username, password,
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(result.isSuccess(), "Registration should succeed with special characters");
        assertEquals(username, result.getUser().getUsername(), "Username should match exactly");
    }
    
    /**
     * Test Case 11: Register with special characters in password
     * Expected: Should handle special characters correctly
     */
    @Test
    @DisplayName("Register should handle special characters in password")
    void testRegisterSpecialCharactersPassword() {
        String username = "testuser";
        String password = "p@$$w0rd!#%&*()";
        
        AuthResult result = authService.register(getTestUserId(), username, password,
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(result.isSuccess(), "Registration should succeed with special password");
        assertNotNull(result.getUser(), "User should be created");
    }
    
    /**
     * Test Case 12: Register with long username
     * Expected: Should handle long usernames correctly
     */
    @Test
    @DisplayName("Register should handle long username")
    void testRegisterLongUsername() {
        StringBuilder longUsername = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            longUsername.append("a");
        }
        String password = "password123";
        
        AuthResult result = authService.register(getTestUserId(), longUsername.toString(), password,
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(result.isSuccess(), "Registration should succeed with long username");
        assertEquals(longUsername.toString(), result.getUser().getUsername(), 
                    "Long username should match");
    }
    
    /**
     * Test Case 13: Register with long password
     * Expected: Should handle long passwords correctly
     */
    @Test
    @DisplayName("Register should handle long password")
    void testRegisterLongPassword() {
        String username = "testuser";
        StringBuilder longPassword = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            longPassword.append("a");
        }
        
        AuthResult result = authService.register(getTestUserId(), username, longPassword.toString(),
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(result.isSuccess(), "Registration should succeed with long password");
        assertNotNull(result.getUser(), "User should be created");
    }
    
    /**
     * Test Case 14: Register with Unicode characters
     * Expected: Should handle Unicode characters correctly
     */
    @Test
    @DisplayName("Register should handle Unicode characters")
    void testRegisterUnicode() {
        String username = "用户名🔐";
        String password = "пароль密码";
        
        AuthResult result = authService.register(getTestUserId(), username, password,
                                                  "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(result.isSuccess(), "Registration should succeed with Unicode");
        assertEquals(username, result.getUser().getUsername(), "Unicode username should match");
    }
    
    // ==================== LOGIN TESTS ====================
    
    /**
     * Test Case 15: Login with null username
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Login should fail with null username")
    void testLoginNullUsername() {
        AuthResult result = authService.login(null, "password123");
        
        assertFalse(result.isSuccess(), "Login should fail");
        assertEquals("Username cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 16: Login with empty username
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Login should fail with empty username")
    void testLoginEmptyUsername() {
        AuthResult result = authService.login("", "password123");
        
        assertFalse(result.isSuccess(), "Login should fail");
        assertEquals("Username cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 17: Login with whitespace-only username
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Login should fail with whitespace-only username")
    void testLoginWhitespaceUsername() {
        AuthResult result = authService.login("   ", "password123");
        
        assertFalse(result.isSuccess(), "Login should fail");
        assertEquals("Username cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 18: Login with null password
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Login should fail with null password")
    void testLoginNullPassword() {
        AuthResult result = authService.login("testuser", null);
        
        assertFalse(result.isSuccess(), "Login should fail");
        assertEquals("Password cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 19: Login with empty password
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Login should fail with empty password")
    void testLoginEmptyPassword() {
        AuthResult result = authService.login("testuser", "");
        
        assertFalse(result.isSuccess(), "Login should fail");
        assertEquals("Password cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 20: Login with whitespace-only password
     * Expected: Should return failure with appropriate message
     */
    @Test
    @DisplayName("Login should fail with whitespace-only password")
    void testLoginWhitespacePassword() {
        AuthResult result = authService.login("testuser", "   ");
        
        assertFalse(result.isSuccess(), "Login should fail");
        assertEquals("Password cannot be empty", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 21: Login with non-existent user
     * Expected: Should return failure with generic message
     */
    @Test
    @DisplayName("Login should fail with non-existent user")
    void testLoginNonExistentUser() {
        AuthResult result = authService.login("nonexistent", "password123");
        
        assertFalse(result.isSuccess(), "Login should fail");
        assertEquals("Invalid username or password", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 22: Login with incorrect password
     * Expected: Should return failure with generic message
     */
    @Test
    @DisplayName("Login should fail with incorrect password")
    void testLoginIncorrectPassword() {
        String username = "testuser";
        String correctPassword = "password123";
        String wrongPassword = "wrongPassword";
        
        authService.register(getTestUserId(), username, correctPassword,
                           "test@example.com", "1234567890", "Test User", "customer");
        AuthResult result = authService.login(username, wrongPassword);
        
        assertFalse(result.isSuccess(), "Login should fail");
        assertEquals("Invalid username or password", result.getMessage());
        assertNull(result.getUser(), "User should be null");
    }
    
    /**
     * Test Case 23: Successful login
     * Expected: Should authenticate user and return user object
     */
    @Test
    @DisplayName("Login should succeed with correct credentials")
    void testLoginSuccess() {
        String username = "testuser";
        String password = "password123";
        
        AuthResult registerResult = authService.register(getTestUserId(), username, password,
                                                         "test@example.com", "1234567890", "Test User", "customer");
        assertTrue(registerResult.isSuccess(), "Registration should succeed");
        
        AuthResult loginResult = authService.login(username, password);
        
        assertTrue(loginResult.isSuccess(), "Login should succeed");
        assertEquals("Login successful", loginResult.getMessage());
        assertNotNull(loginResult.getUser(), "User should not be null");
        assertEquals(username, loginResult.getUser().getUsername(), "Username should match");
        assertEquals(registerResult.getUser().getUserId(), loginResult.getUser().getUserId(), 
                    "User ID should match");
    }
    
    /**
     * Test Case 24: Login password is case-sensitive
     * Expected: Password with different case should fail
     */
    @Test
    @DisplayName("Login should be case-sensitive for password")
    void testLoginPasswordCaseSensitive() {
        String username = "testuser";
        String password = "Password123";
        
        authService.register(getTestUserId(), username, password,
                           "test@example.com", "1234567890", "Test User", "customer");
        
        AuthResult result1 = authService.login(username, "password123");
        assertFalse(result1.isSuccess(), "Login should fail with different case");
        
        AuthResult result2 = authService.login(username, "PASSWORD123");
        assertFalse(result2.isSuccess(), "Login should fail with different case");
        
        AuthResult result3 = authService.login(username, "Password123");
        assertTrue(result3.isSuccess(), "Login should succeed with exact case");
    }
    
    /**
     * Test Case 25: Login username is case-sensitive
     * Expected: Username with different case should fail
     */
    @Test
    @DisplayName("Login should be case-sensitive for username")
    void testLoginUsernameCaseSensitive() {
        String username = "TestUser";
        String password = "password123";
        
        authService.register(getTestUserId(), username, password,
                           "test@example.com", "1234567890", "Test User", "customer");
        
        AuthResult result1 = authService.login("testuser", password);
        assertFalse(result1.isSuccess(), "Login should fail with different username case");
        
        AuthResult result2 = authService.login("TESTUSER", password);
        assertFalse(result2.isSuccess(), "Login should fail with different username case");
        
        AuthResult result3 = authService.login("TestUser", password);
        assertTrue(result3.isSuccess(), "Login should succeed with exact username case");
    }
    
    /**
     * Test Case 26: Multiple login attempts
     * Expected: Should allow multiple successful logins
     */
    @Test
    @DisplayName("Login should handle multiple login attempts")
    void testMultipleLoginAttempts() {
        String username = "testuser";
        String password = "password123";
        
        authService.register(getTestUserId(), username, password,
                           "test@example.com", "1234567890", "Test User", "customer");
        
        AuthResult result1 = authService.login(username, password);
        assertTrue(result1.isSuccess(), "First login should succeed");
        
        AuthResult result2 = authService.login(username, password);
        assertTrue(result2.isSuccess(), "Second login should succeed");
        
        AuthResult result3 = authService.login(username, password);
        assertTrue(result3.isSuccess(), "Third login should succeed");
    }
    
    /**
     * Test Case 27: Login with special characters in credentials
     * Expected: Should handle special characters correctly
     */
    @Test
    @DisplayName("Login should handle special characters")
    void testLoginSpecialCharacters() {
        String username = "user@test#123!";
        String password = "p@$$w0rd!#%";
        
        authService.register(getTestUserId(), username, password,
                           "test@example.com", "1234567890", "Test User", "customer");
        AuthResult result = authService.login(username, password);
        
        assertTrue(result.isSuccess(), "Login should succeed with special characters");
        assertEquals(username, result.getUser().getUsername(), "Username should match");
    }
    
    /**
     * Test Case 28: Login with Unicode characters
     * Expected: Should handle Unicode characters correctly
     */
    @Test
    @DisplayName("Login should handle Unicode characters")
    void testLoginUnicode() {
        String username = "用户名🔐";
        String password = "пароль密码";
        
        authService.register(getTestUserId(), username, password,
                           "test@example.com", "1234567890", "Test User", "customer");
        AuthResult result = authService.login(username, password);
        
        assertTrue(result.isSuccess(), "Login should succeed with Unicode");
        assertEquals(username, result.getUser().getUsername(), "Unicode username should match");
    }
    
    // ==================== INTEGRATION TESTS ====================
    
    /**
     * Test Case 29: Complete registration and login workflow
     * Expected: Full workflow should work seamlessly
     */
    @Test
    @DisplayName("Should handle complete registration and login workflow")
    void testCompleteWorkflow() {
        String userId = getTestUserId();
        String username = "workflowuser";
        String password = "workflowpass123";
        
        // Register
        AuthResult registerResult = authService.register(userId, username, password,
                                                         "test@example.com", "1234567890", "Test User", "customer");
        assertTrue(registerResult.isSuccess(), "Registration should succeed");
        assertEquals(userId, registerResult.getUser().getUserId(), "User ID should match");
        
        // Login
        AuthResult loginResult = authService.login(username, password);
        assertTrue(loginResult.isSuccess(), "Login should succeed");
        assertEquals(userId, loginResult.getUser().getUserId(), "User ID should be consistent");
        
        // Try wrong password
        AuthResult wrongPassResult = authService.login(username, "wrongpassword");
        assertFalse(wrongPassResult.isSuccess(), "Login with wrong password should fail");
    }
    
    /**
     * Test Case 30: Multiple users can login independently
     * Expected: Each user should authenticate with their own password
     */
    @Test
    @DisplayName("Should handle multiple independent users")
    void testMultipleIndependentUsers() {
        // Register multiple users
        authService.register(getTestUserId(), "alice", "alicepass",
                           "alice@example.com", "1111111111", "Alice", "customer");
        authService.register(getTestUserId(), "bob", "bobpass",
                           "bob@example.com", "2222222222", "Bob", "customer");
        authService.register(getTestUserId(), "charlie", "charliepass",
                           "charlie@example.com", "3333333333", "Charlie", "customer");
        
        // Each user should login with their own password
        assertTrue(authService.login("alice", "alicepass").isSuccess(), 
                  "Alice should login with her password");
        assertTrue(authService.login("bob", "bobpass").isSuccess(), 
                  "Bob should login with his password");
        assertTrue(authService.login("charlie", "charliepass").isSuccess(), 
                  "Charlie should login with his password");
        
        // Cross-password attempts should fail
        assertFalse(authService.login("alice", "bobpass").isSuccess(), 
                   "Alice should not login with Bob's password");
        assertFalse(authService.login("bob", "charliepass").isSuccess(), 
                   "Bob should not login with Charlie's password");
        assertFalse(authService.login("charlie", "alicepass").isSuccess(), 
                   "Charlie should not login with Alice's password");
    }
    
    /**
     * Test Case 31: Register and login with long credentials
     * Expected: Should handle long credentials in full workflow
     */
    @Test
    @DisplayName("Should handle long credentials in complete workflow")
    void testLongCredentialsWorkflow() {
        StringBuilder longUsername = new StringBuilder();
        StringBuilder longPassword = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            longUsername.append("user");
            longPassword.append("pass");
        }
        
        String username = longUsername.toString();
        String password = longPassword.toString();
        
        AuthResult registerResult = authService.register(getTestUserId(), username, password,
                                                         "test@example.com", "1234567890", "Test User", "customer");
        assertTrue(registerResult.isSuccess(), "Registration should succeed with long credentials");
        
        AuthResult loginResult = authService.login(username, password);
        assertTrue(loginResult.isSuccess(), "Login should succeed with long credentials");
    }
    
    /**
     * Test Case 32: Verify files are created during registration
     * Expected: Both user and password files should be created
     */
    @Test
    @DisplayName("Should create database files during registration")
    void testFilesCreatedOnRegistration() {
        assertFalse(userFile.exists(), "User file should not exist initially");
        assertFalse(passwordFile.exists(), "Password file should not exist initially");
        
        authService.register(getTestUserId(), "testuser", "password123",
                           "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(userFile.exists(), "User file should be created");
        assertTrue(passwordFile.exists(), "Password file should be created");
        assertTrue(userFile.length() > 0, "User file should not be empty");
        assertTrue(passwordFile.length() > 0, "Password file should not be empty");
    }
    
    /**
     * Test Case 33: Verify user data persists across service instances
     * Expected: New service instance should be able to login existing user
     */
    @Test
    @DisplayName("Should persist user data across service instances")
    void testDataPersistence() {
        String username = "persistuser";
        String password = "persistpass";
        
        // Register with first instance
        authService.register(getTestUserId(), username, password,
                           "test@example.com", "1234567890", "Test User", "customer");
        
        // Create new service instance
        AuthServiceImpl newAuthService = new AuthServiceImpl();
        
        // Login with new instance
        AuthResult result = newAuthService.login(username, password);
        assertTrue(result.isSuccess(), "Login should succeed with new service instance");
        assertEquals(username, result.getUser().getUsername(), "Username should match");
    }
    
    /**
     * Test Case 34: Verify trimming behavior
     * Expected: Whitespace around valid input should be rejected
     */
    @Test
    @DisplayName("Should not trim whitespace from credentials")
    void testNoTrimming() {
        String username = " testuser ";
        String password = " password ";
        
        // These should work with whitespace usernames
        AuthResult registerResult = authService.register(getTestUserId(), username, password,
                                                         "test@example.com", "1234567890", "Test User", "customer");
        assertTrue(registerResult.isSuccess(), "Registration should succeed (validation only checks if trim is empty)");
    }
    
    /**
     * Test Case 35: Edge case - username and password are the same
     * Expected: Should allow username and password to be identical
     */
    @Test
    @DisplayName("Should allow username and password to be the same")
    void testSameUsernamePassword() {
        String credentials = "sameCredentials123";
        
        AuthResult registerResult = authService.register(getTestUserId(), credentials, credentials,
                                                         "test@example.com", "1234567890", "Test User", "customer");
        assertTrue(registerResult.isSuccess(), "Registration should succeed");
        
        AuthResult loginResult = authService.login(credentials, credentials);
        assertTrue(loginResult.isSuccess(), "Login should succeed");
    }
    
    /**
     * Test Case 36: Verify error message consistency
     * Expected: Login failures should use generic message for security
     */
    @Test
    @DisplayName("Should use generic error message for security")
    void testGenericErrorMessages() {
        String username = "testuser";
        String password = "password123";
        
        authService.register(getTestUserId(), username, password,
                           "test@example.com", "1234567890", "Test User", "customer");
        
        // Wrong password
        AuthResult wrongPass = authService.login(username, "wrongpass");
        assertEquals("Invalid username or password", wrongPass.getMessage(), 
                    "Should use generic message");
        
        // Non-existent user
        AuthResult wrongUser = authService.login("wronguser", password);
        assertEquals("Invalid username or password", wrongUser.getMessage(), 
                    "Should use same generic message");
    }
    
    /**
     * Helper method to recursively delete a directory and its contents
     */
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

