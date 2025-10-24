package auth.repository;

import internal.models.Schema;
import internal.models.schemas.User;

import org.json.JSONObject;
import org.junit.jupiter.api.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for UserRepository
 * Tests user creation, retrieval, and ID generation functionality
 */
public class UserRepositoryTest {
    
    private static final String TEST_DB_NAME = "database";
    private UserRepository userRepository;
    private File dbDir;
    private File userFile;
    
    @BeforeEach
    void setUp() {
        // Create database directory structure for testing
        dbDir = new File(TEST_DB_NAME);
        if (!dbDir.exists()) {
            dbDir.mkdir();
        }
        
        userFile = new File(dbDir, Schema.USERS.tableName());
        // Delete user file if it exists from previous test
        if (userFile.exists()) {
            userFile.delete();
        }
        
        userRepository = new UserRepository();
    }
    
    @AfterEach
    void tearDown() {
        // Clean up test files
        if (userFile.exists()) {
            userFile.delete();
        }
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
    }
    
    /**
     * Test Case 1: Save a new user
     * Expected: User should be saved successfully and file should be created
     */
    @Test
    @DisplayName("Should save a new user successfully")
    void testSaveUserNewUser() {
        String userId = "1";
        String username = "testuser";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        
        boolean result = userRepository.saveUser(user);
        
        assertTrue(result, "Should return true when saving a new user");
        assertTrue(userFile.exists(), "User file should be created");
        assertTrue(userFile.length() > 0, "User file should not be empty");
    }
    
    /**
     * Test Case 2: Save user with duplicate username
     * Expected: Should return false and not create duplicate
     */
    @Test
    @DisplayName("Should reject duplicate username")
    void testSaveUserDuplicateUsername() {
        String userId1 = "1";
        String userId2 = "2";
        String username = "testuser";
        User user1 = new User(userId1, username, "test1@example.com", "1234567890", "Test User 1", "customer");
        User user2 = new User(userId2, username, "test2@example.com", "0987654321", "Test User 2", "customer");
        
        boolean firstSave = userRepository.saveUser(user1);
        boolean secondSave = userRepository.saveUser(user2);
        
        assertTrue(firstSave, "First save should succeed");
        assertFalse(secondSave, "Second save with same username should fail");
    }
    
    /**
     * Test Case 3: Save multiple users with different usernames
     * Expected: All users should be saved successfully
     */
    @Test
    @DisplayName("Should save multiple users with different usernames")
    void testSaveMultipleUsers() {
        User user1 = new User("1", "alice", "alice@example.com", "1111111111", "Alice", "customer");
        User user2 = new User("2", "bob", "bob@example.com", "2222222222", "Bob", "customer");
        User user3 = new User("3", "charlie", "charlie@example.com", "3333333333", "Charlie", "customer");
        
        assertTrue(userRepository.saveUser(user1), "User1 should be saved");
        assertTrue(userRepository.saveUser(user2), "User2 should be saved");
        assertTrue(userRepository.saveUser(user3), "User3 should be saved");
    }
    
    /**
     * Test Case 4: Find user by username - user exists
     * Expected: Should return the correct User object
     */
    @Test
    @DisplayName("Should find user by username when user exists")
    void testFindByUsernameExists() {
        String userId = "1";
        String username = "testuser";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        userRepository.saveUser(user);
        
        User foundUser = userRepository.findByUsername(username);
        
        assertNotNull(foundUser, "User should be found");
        assertEquals(userId, foundUser.getUserId(), "User ID should match");
        assertEquals(username, foundUser.getUsername(), "Username should match");
    }
    
    /**
     * Test Case 5: Find user by username - user doesn't exist
     * Expected: Should return null
     */
    @Test
    @DisplayName("Should return null when user doesn't exist")
    void testFindByUsernameNotExists() {
        User foundUser = userRepository.findByUsername("nonexistent");
        
        assertNull(foundUser, "Should return null for non-existent user");
    }
    
    /**
     * Test Case 6: Find user by ID - user exists
     * Expected: Should return the correct User object
     */
    @Test
    @DisplayName("Should find user by ID when user exists")
    void testFindByIdExists() {
        String userId = "1";
        String username = "testuser";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        userRepository.saveUser(user);
        
        User foundUser = userRepository.findById(userId);
        
        assertNotNull(foundUser, "User should be found");
        assertEquals(userId, foundUser.getUserId(), "User ID should match");
        assertEquals(username, foundUser.getUsername(), "Username should match");
    }
    
    /**
     * Test Case 7: Find user by ID - user doesn't exist
     * Expected: Should return null
     */
    @Test
    @DisplayName("Should return null when user ID doesn't exist")
    void testFindByIdNotExists() {
        User foundUser = userRepository.findById("999");
        
        assertNull(foundUser, "Should return null for non-existent user ID");
    }
    
    /**
     * Test Case 8: Find by username among multiple users
     * Expected: Should find the correct user
     */
    @Test
    @DisplayName("Should find correct user among multiple users")
    void testFindByUsernameAmongMultiple() {
        User user1 = new User("1", "alice", "alice@example.com", "1111111111", "Alice", "customer");
        User user2 = new User("2", "bob", "bob@example.com", "2222222222", "Bob", "customer");
        User user3 = new User("3", "charlie", "charlie@example.com", "3333333333", "Charlie", "customer");
        
        userRepository.saveUser(user1);
        userRepository.saveUser(user2);
        userRepository.saveUser(user3);
        
        User foundUser = userRepository.findByUsername("bob");
        
        assertNotNull(foundUser, "User should be found");
        assertEquals("2", foundUser.getUserId(), "Should find correct user ID");
        assertEquals("bob", foundUser.getUsername(), "Should find correct username");
    }
    
    /**
     * Test Case 9: Generate user ID for empty database
     * Expected: Should generate ID "1"
     */
    @Test
    @DisplayName("Should generate first user ID as '1'")
    void testGenerateUserIdFirst() {
        String userId = userRepository.generateUserId();
        
        assertEquals("1", userId, "First user ID should be '1'");
    }
    
    /**
     * Test Case 10: Generate sequential user IDs
     * Expected: IDs should increment sequentially
     */
    @Test
    @DisplayName("Should generate sequential user IDs")
    void testGenerateUserIdSequential() {
        User user1 = new User(userRepository.generateUserId(), "alice", "alice@example.com", "1111111111", "Alice", "customer");
        userRepository.saveUser(user1);
        
        User user2 = new User(userRepository.generateUserId(), "bob", "bob@example.com", "2222222222", "Bob", "customer");
        userRepository.saveUser(user2);
        
        User user3 = new User(userRepository.generateUserId(), "charlie", "charlie@example.com", "3333333333", "Charlie", "customer");
        userRepository.saveUser(user3);
        
        assertEquals("1", user1.getUserId(), "First user ID should be '1'");
        assertEquals("2", user2.getUserId(), "Second user ID should be '2'");
        assertEquals("3", user3.getUserId(), "Third user ID should be '3'");
    }
    
    /**
     * Test Case 11: Generate user ID with gaps in existing IDs
     * Expected: Should skip existing IDs and find next available
     */
    @Test
    @DisplayName("Should handle gaps in user IDs")
    void testGenerateUserIdWithGaps() throws IOException {
        // Manually create users with gaps (IDs 1, 3, 5)
        JSONObject users = new JSONObject();
        
        JSONObject user1 = new JSONObject();
        user1.put("username", "user1");
        users.put("1", user1);
        
        JSONObject user3 = new JSONObject();
        user3.put("username", "user3");
        users.put("3", user3);
        
        JSONObject user5 = new JSONObject();
        user5.put("username", "user5");
        users.put("5", user5);
        
        FileWriter writer = new FileWriter(userFile);
        writer.write(users.toString(2));
        writer.close();
        
        String newUserId = userRepository.generateUserId();
        
        // Should generate "4" (length + 1 = 3 + 1 = 4)
        assertEquals("4", newUserId, "Should generate ID based on user count");
    }
    
    /**
     * Test Case 12: Handle non-existent user file
     * Expected: Should not throw exception and return appropriate values
     */
    @Test
    @DisplayName("Should handle non-existent user file gracefully")
    void testNonExistentUserFile() {
        // Ensure file doesn't exist
        if (userFile.exists()) {
            userFile.delete();
        }
        
        assertFalse(userFile.exists(), "User file should not exist");
        
        // These should not throw exceptions
        assertDoesNotThrow(() -> {
            User foundUser = userRepository.findByUsername("testuser");
            assertNull(foundUser, "Should return null when file doesn't exist");
        });
        
        assertDoesNotThrow(() -> {
            String userId = userRepository.generateUserId();
            assertEquals("1", userId, "Should generate first ID when file doesn't exist");
        });
    }
    
    /**
     * Test Case 13: Handle empty user file
     * Expected: Should handle empty file gracefully
     */
    @Test
    @DisplayName("Should handle empty user file gracefully")
    void testEmptyUserFile() throws IOException {
        // Create an empty user file
        assertTrue(userFile.createNewFile(), "Should create user file");
        assertEquals(0, userFile.length(), "User file should be empty");
        
        assertDoesNotThrow(() -> {
            User foundUser = userRepository.findByUsername("testuser");
            assertNull(foundUser, "Should return null when file is empty");
        });
        
        String userId = userRepository.generateUserId();
        assertEquals("1", userId, "Should generate first ID when file is empty");
    }
    
    /**
     * Test Case 14: Handle corrupted user file
     * Expected: Should handle invalid JSON gracefully
     */
    @Test
    @DisplayName("Should handle corrupted user file gracefully")
    void testCorruptedUserFile() throws IOException {
        // Create a corrupted user file
        FileWriter writer = new FileWriter(userFile);
        writer.write("{ this is not valid json }");
        writer.close();
        
        // These should not throw exceptions
        assertDoesNotThrow(() -> {
            User foundUser = userRepository.findByUsername("testuser");
            assertNull(foundUser, "Should return null for corrupted file");
        });
        
        assertDoesNotThrow(() -> {
            String userId = userRepository.generateUserId();
            assertEquals("1", userId, "Should generate first ID for corrupted file");
        });
    }
    
    /**
     * Test Case 15: Username with special characters
     * Expected: Should handle special characters correctly
     */
    @Test
    @DisplayName("Should handle usernames with special characters")
    void testUsernameSpecialCharacters() {
        String userId = "1";
        String username = "test@user#123!";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(userRepository.saveUser(user), "Should save user with special characters");
        
        User foundUser = userRepository.findByUsername(username);
        assertNotNull(foundUser, "Should find user with special characters");
        assertEquals(username, foundUser.getUsername(), "Username should match exactly");
    }
    
    /**
     * Test Case 16: Username with Unicode characters
     * Expected: Should handle Unicode characters correctly
     */
    @Test
    @DisplayName("Should handle usernames with Unicode characters")
    void testUsernameUnicode() {
        String userId = "1";
        String username = "用户名🔐";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(userRepository.saveUser(user), "Should save user with Unicode characters");
        
        User foundUser = userRepository.findByUsername(username);
        assertNotNull(foundUser, "Should find user with Unicode characters");
        assertEquals(username, foundUser.getUsername(), "Unicode username should match exactly");
    }
    
    /**
     * Test Case 17: Very long username
     * Expected: Should handle long usernames correctly
     */
    @Test
    @DisplayName("Should handle very long usernames")
    void testVeryLongUsername() {
        String userId = "1";
        StringBuilder longUsernameBuilder = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            longUsernameBuilder.append("a");
        }
        String longUsername = longUsernameBuilder.toString();
        User user = new User(userId, longUsername, "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(userRepository.saveUser(user), "Should save user with long username");
        
        User foundUser = userRepository.findByUsername(longUsername);
        assertNotNull(foundUser, "Should find user with long username");
        assertEquals(longUsername, foundUser.getUsername(), "Long username should match exactly");
    }
    
    /**
     * Test Case 18: Empty username
     * Expected: Should handle empty username
     */
    @Test
    @DisplayName("Should handle empty username")
    void testEmptyUsername() {
        String userId = "1";
        String username = "";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(userRepository.saveUser(user), "Should save user with empty username");
        
        User foundUser = userRepository.findByUsername(username);
        assertNotNull(foundUser, "Should find user with empty username");
        assertEquals(username, foundUser.getUsername(), "Empty username should match");
    }
    
    /**
     * Test Case 19: Username case sensitivity
     * Expected: Usernames should be case-sensitive
     */
    @Test
    @DisplayName("Should treat usernames as case-sensitive")
    void testUsernameCaseSensitivity() {
        String userId = "1";
        String username = "TestUser";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        userRepository.saveUser(user);
        
        User foundExact = userRepository.findByUsername("TestUser");
        User foundLower = userRepository.findByUsername("testuser");
        User foundUpper = userRepository.findByUsername("TESTUSER");
        
        assertNotNull(foundExact, "Should find user with exact case");
        assertNull(foundLower, "Should not find user with different case");
        assertNull(foundUpper, "Should not find user with different case");
    }
    
    /**
     * Test Case 20: Verify JSON file formatting
     * Expected: User file should be properly formatted with indentation
     */
    @Test
    @DisplayName("Should save user file with proper JSON formatting")
    void testJsonFormatting() throws IOException {
        String userId = "1";
        String username = "testuser";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        userRepository.saveUser(user);
        
        // Read the file content
        java.io.FileReader reader = new java.io.FileReader(userFile);
        StringBuilder content = new StringBuilder();
        int ch;
        while ((ch = reader.read()) != -1) {
            content.append((char) ch);
        }
        reader.close();
        
        String fileContent = content.toString();
        // Verify the file is valid JSON
        assertDoesNotThrow(() -> new JSONObject(fileContent), "File content should be valid JSON");
        assertTrue(fileContent.contains(userId), "File should contain the userId");
        assertTrue(fileContent.contains(username), "File should contain the username");
        // Verify proper formatting with indentation (2 spaces from toString(2))
        assertTrue(fileContent.length() > userId.length() + username.length() + 10, 
                   "File should have formatted content");
    }
    
    /**
     * Test Case 21: Verify user data structure in JSON
     * Expected: User should be saved with correct structure
     */
    @Test
    @DisplayName("Should save user with correct JSON structure")
    void testUserDataStructure() throws IOException {
        String userId = "1";
        String username = "testuser";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        userRepository.saveUser(user);
        
        // Read and verify the JSON structure
        java.io.FileReader reader = new java.io.FileReader(userFile);
        JSONObject users = new JSONObject(new org.json.JSONTokener(reader));
        reader.close();
        
        assertTrue(users.has(userId), "JSON should have user ID as key");
        JSONObject userData = users.getJSONObject(userId);
        assertTrue(userData.has("username"), "User data should have username field");
        assertEquals(username, userData.getString("username"), "Username in JSON should match");
    }
    
    /**
     * Test Case 22: Find by ID with multiple users
     * Expected: Should find the correct user by ID
     */
    @Test
    @DisplayName("Should find correct user by ID among multiple users")
    void testFindByIdAmongMultiple() {
        User user1 = new User("1", "alice", "alice@example.com", "1111111111", "Alice", "customer");
        User user2 = new User("2", "bob", "bob@example.com", "2222222222", "Bob", "customer");
        User user3 = new User("3", "charlie", "charlie@example.com", "3333333333", "Charlie", "customer");
        
        userRepository.saveUser(user1);
        userRepository.saveUser(user2);
        userRepository.saveUser(user3);
        
        User foundUser = userRepository.findById("2");
        
        assertNotNull(foundUser, "User should be found");
        assertEquals("2", foundUser.getUserId(), "Should find correct user ID");
        assertEquals("bob", foundUser.getUsername(), "Should find correct username");
    }
    
    /**
     * Test Case 23: Generate unique IDs even when IDs exist
     * Expected: Should generate ID that doesn't already exist
     */
    @Test
    @DisplayName("Should generate unique ID that doesn't already exist")
    void testGenerateUniqueId() throws IOException {
        // Create a scenario where ID "4" already exists but not "2" or "3"
        JSONObject users = new JSONObject();
        
        JSONObject user1 = new JSONObject();
        user1.put("username", "user1");
        users.put("1", user1);
        
        JSONObject user4 = new JSONObject();
        user4.put("username", "user4");
        users.put("4", user4);
        
        FileWriter writer = new FileWriter(userFile);
        writer.write(users.toString(2));
        writer.close();
        
        // length = 2, so next ID should be 3
        String newUserId = userRepository.generateUserId();
        assertEquals("3", newUserId, "Should generate ID 3 (length + 1)");
        
        // Now save that user and generate another
        User newUser = new User(newUserId, "user3", "user3@example.com", "3333333333", "User Three", "customer");
        userRepository.saveUser(newUser);
        
        // After saving user3, length = 3, next should be 4, but 4 exists, so should be 5
        String nextUserId = userRepository.generateUserId();
        assertEquals("5", nextUserId, "Should skip existing ID and generate 5");
    }
    
    /**
     * Test Case 24: Save user and verify it persists
     * Expected: User should be retrievable after saving
     */
    @Test
    @DisplayName("Should persist user data after saving")
    void testUserPersistence() {
        String userId = "1";
        String username = "testuser";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        
        // Save user
        userRepository.saveUser(user);
        
        // Create new repository instance to ensure data is read from file
        UserRepository newRepository = new UserRepository();
        
        User foundUser = newRepository.findByUsername(username);
        assertNotNull(foundUser, "User should be found after saving");
        assertEquals(userId, foundUser.getUserId(), "User ID should match");
        assertEquals(username, foundUser.getUsername(), "Username should match");
    }

    /**
     * Test Case 26: listAllUsers returns all saved users
     */
    @Test
    @DisplayName("Should list all users via listAllUsers")
    void testListAllUsers() {
        User user1 = new User("10", "u10", "u10@example.com", "0400000000", "U Ten", "user");
        User user2 = new User("11", "u11", "u11@example.com", "0400000001", "U Eleven", "admin");
        assertTrue(userRepository.saveUser(user1));
        assertTrue(userRepository.saveUser(user2));

        org.json.JSONObject all = userRepository.listAllUsers();
        assertNotNull(all);
        assertTrue(all.has("10"));
        assertTrue(all.has("11"));
    }

    /**
     * Test Case 27: deleteUserById removes user by id
     */
    @Test
    @DisplayName("Should delete user by id")
    void testDeleteUserById() {
        User user = new User("42", "delme", "d@example.com", "0400000042", "Delete Me", "user");
        assertTrue(userRepository.saveUser(user));

        boolean removed = userRepository.deleteUserById("42");
        assertTrue(removed, "deleteUserById should return true");
        assertNull(userRepository.findById("42"), "User should be removed");
    }
    
    /**
     * Test Case 25: Whitespace in username
     * Expected: Should handle usernames with whitespace
     */
    @Test
    @DisplayName("Should handle usernames with whitespace")
    void testUsernameWithWhitespace() {
        String userId = "1";
        String username = "test user name";
        User user = new User(userId, username, "test@example.com", "1234567890", "Test User", "customer");
        
        assertTrue(userRepository.saveUser(user), "Should save user with whitespace in username");
        
        User foundUser = userRepository.findByUsername(username);
        assertNotNull(foundUser, "Should find user with whitespace in username");
        assertEquals(username, foundUser.getUsername(), "Username with whitespace should match exactly");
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

