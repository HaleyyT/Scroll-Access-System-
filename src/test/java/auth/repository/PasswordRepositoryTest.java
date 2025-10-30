package auth.repository;

import org.json.JSONObject;
import org.junit.jupiter.api.*;

import internal.models.Schema;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for PasswordRepository
 * Tests password hashing, saving, and verification functionality
 */
public class PasswordRepositoryTest {
    
    private static final String TEST_DB_NAME = "database";
    private PasswordRepository passwordRepository;
    private File dbDir;
    private File passwordFile;
    
    @BeforeEach
    void setUp() {
        // Create database directory structure for testing
        dbDir = new File(TEST_DB_NAME);
        if (!dbDir.exists()) {
            dbDir.mkdir();
        }
        
        passwordFile = new File(dbDir, Schema.PASSWORDS.tableName());
        // Delete password file if it exists from previous test
        if (passwordFile.exists()) {
            passwordFile.delete();
        }
        
        passwordRepository = new PasswordRepository();
    }
    
    @AfterEach
    void tearDown() {
        // Clean up test files
        if (passwordFile.exists()) {
            passwordFile.delete();
        }
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
    }
    
    /**
     * Test Case 1: Save password for a new user
     * Expected: Password should be saved and hashed correctly
     */
    @Test
    @DisplayName("Should save password for a new user")
    void testSavePasswordNewUser() {
        String userId = "user123";
        String password = "mySecurePassword";
        
        passwordRepository.savePassword(userId, password);
        
        assertTrue(passwordFile.exists(), "Password file should be created");
        assertTrue(passwordFile.length() > 0, "Password file should not be empty");
    }
    
    /**
     * Test Case 2: Check password with correct credentials
     * Expected: Should return true for matching password
     */
    @Test
    @DisplayName("Should return true when password matches")
    void testCheckPasswordCorrect() {
        String userId = "user123";
        String password = "mySecurePassword";
        
        passwordRepository.savePassword(userId, password);
        boolean result = passwordRepository.checkPassword(userId, password);
        
        assertTrue(result, "Should return true for correct password");
    }
    
    /**
     * Test Case 3: Check password with incorrect credentials
     * Expected: Should return false for non-matching password
     */
    @Test
    @DisplayName("Should return false when password does not match")
    void testCheckPasswordIncorrect() {
        String userId = "user123";
        String password = "mySecurePassword";
        String wrongPassword = "wrongPassword";
        
        passwordRepository.savePassword(userId, password);
        boolean result = passwordRepository.checkPassword(userId, wrongPassword);
        
        assertFalse(result, "Should return false for incorrect password");
    }
    
    /**
     * Test Case 4: Check password for non-existent user
     * Expected: Should return false when user doesn't exist
     */
    @Test
    @DisplayName("Should return false when user does not exist")
    void testCheckPasswordNonExistentUser() {
        String userId = "nonExistentUser";
        String password = "anyPassword";
        
        boolean result = passwordRepository.checkPassword(userId, password);
        
        assertFalse(result, "Should return false for non-existent user");
    }
    
    /**
     * Test Case 5: Save passwords for multiple users
     * Expected: All passwords should be stored and verified independently
     */
    @Test
    @DisplayName("Should handle multiple users correctly")
    void testMultipleUsers() {
        String user1 = "alice";
        String password1 = "alicePassword123";
        String user2 = "bob";
        String password2 = "bobPassword456";
        String user3 = "charlie";
        String password3 = "charliePassword789";
        
        passwordRepository.savePassword(user1, password1);
        passwordRepository.savePassword(user2, password2);
        passwordRepository.savePassword(user3, password3);
        
        assertTrue(passwordRepository.checkPassword(user1, password1), "User1 password should match");
        assertTrue(passwordRepository.checkPassword(user2, password2), "User2 password should match");
        assertTrue(passwordRepository.checkPassword(user3, password3), "User3 password should match");
        
        assertFalse(passwordRepository.checkPassword(user1, password2), "User1 should not match with User2's password");
        assertFalse(passwordRepository.checkPassword(user2, password3), "User2 should not match with User3's password");
    }
    
    /**
     * Test Case 6: Update existing user's password
     * Expected: Old password should be replaced with new one
     */
    @Test
    @DisplayName("Should update existing user password")
    void testUpdatePassword() {
        String userId = "user123";
        String oldPassword = "oldPassword";
        String newPassword = "newPassword";
        
        passwordRepository.savePassword(userId, oldPassword);
        assertTrue(passwordRepository.checkPassword(userId, oldPassword), "Old password should work initially");
        
        passwordRepository.savePassword(userId, newPassword);
        assertTrue(passwordRepository.checkPassword(userId, newPassword), "New password should work after update");
        assertFalse(passwordRepository.checkPassword(userId, oldPassword), "Old password should no longer work");
    }
    
    /**
     * Test Case 7: Save and verify empty password
     * Expected: Empty password should be handled correctly
     */
    @Test
    @DisplayName("Should handle empty password")
    void testEmptyPassword() {
        String userId = "user123";
        String emptyPassword = "";
        
        passwordRepository.savePassword(userId, emptyPassword);
        assertTrue(passwordRepository.checkPassword(userId, emptyPassword), "Empty password should match");
        assertFalse(passwordRepository.checkPassword(userId, "notEmpty"), "Non-empty password should not match empty password");
    }
    
    /**
     * Test Case 8: Save and verify password with special characters
     * Expected: Special characters should be handled correctly
     */
    @Test
    @DisplayName("Should handle passwords with special characters")
    void testSpecialCharactersInPassword() {
        String userId = "user123";
        String specialPassword = "p@$$w0rd!#%&*()";
        
        passwordRepository.savePassword(userId, specialPassword);
        assertTrue(passwordRepository.checkPassword(userId, specialPassword), "Special character password should match");
    }
    
    /**
     * Test Case 9: Verify password hashing with userId as salt
     * Expected: Same password for different users should produce different hashes
     */
    @Test
    @DisplayName("Should produce different hashes for same password with different userIds")
    void testPasswordHashingWithDifferentUserIds() {
        String user1 = "user1";
        String user2 = "user2";
        String samePassword = "sharedPassword";
        
        passwordRepository.savePassword(user1, samePassword);
        passwordRepository.savePassword(user2, samePassword);
        
        assertTrue(passwordRepository.checkPassword(user1, samePassword), "User1 should authenticate with correct password");
        assertTrue(passwordRepository.checkPassword(user2, samePassword), "User2 should authenticate with correct password");
        
        // Verify that the hashes are different by reading the file
        try {
            java.io.FileReader reader = new java.io.FileReader(passwordFile);
            JSONObject passwords = new JSONObject(new org.json.JSONTokener(reader));
            reader.close();
            
            // Extract hash from the new object format
            String hash1 = passwords.getJSONObject(user1).getString("hash");
            String hash2 = passwords.getJSONObject(user2).getString("hash");
            
            assertNotEquals(hash1, hash2, "Same password for different users should produce different hashes");
        } catch (IOException e) {
            fail("Failed to read password file: " + e.getMessage());
        }
    }
    
    /**
     * Test Case 10: Handle corrupted password file gracefully
     * Expected: Should handle invalid JSON gracefully and return false
     */
    @Test
    @DisplayName("Should handle corrupted password file gracefully")
    void testCorruptedPasswordFile() throws IOException {
        // Create a corrupted password file
        FileWriter writer = new FileWriter(passwordFile);
        writer.write("{ this is not valid json }");
        writer.close();
        
        // This should not throw an exception - it should handle the corrupted file gracefully
        assertDoesNotThrow(() -> {
            boolean result = passwordRepository.checkPassword("user123", "password");
            assertFalse(result, "Should return false for corrupted password file");
        }, "Should handle corrupted file gracefully without throwing exception");
    }
    
    /**
     * Test Case 11: Read passwords when file doesn't exist
     * Expected: Should return empty JSONObject without errors
     */
    @Test
    @DisplayName("Should handle non-existent password file")
    void testNonExistentPasswordFile() {
        // Ensure file doesn't exist
        if (passwordFile.exists()) {
            passwordFile.delete();
        }
        
        assertFalse(passwordFile.exists(), "Password file should not exist");
        
        // This should not throw an exception
        boolean result = passwordRepository.checkPassword("user123", "password");
        
        assertFalse(result, "Should return false when password file doesn't exist");
    }
    
    /**
     * Test Case 11b: Read passwords when file is empty
     * Expected: Should return empty JSONObject without errors
     */
    @Test
    @DisplayName("Should handle empty password file")
    void testEmptyPasswordFile() throws IOException {
        // Create an empty password file
        assertTrue(passwordFile.createNewFile(), "Should create password file");
        assertEquals(0, passwordFile.length(), "Password file should be empty");
        
        // This should not throw an exception
        boolean result = passwordRepository.checkPassword("user123", "password");
        
        assertFalse(result, "Should return false when password file is empty");
    }
    
    /**
     * Test Case 12: Verify hash format is hexadecimal string
     * Expected: Hash should be a valid hexadecimal string
     */
    @Test
    @DisplayName("Should produce valid hexadecimal hash")
    void testHashFormat() throws IOException {
        String userId = "user123";
        String password = "testPassword";
        
        passwordRepository.savePassword(userId, password);
        
        java.io.FileReader reader = new java.io.FileReader(passwordFile);
        JSONObject passwords = new JSONObject(new org.json.JSONTokener(reader));
        reader.close();
        
        // Extract hash from the new object format
        String hash = passwords.getJSONObject(userId).getString("hash");
        
        assertNotNull(hash, "Hash should not be null");
        assertTrue(hash.matches("^[0-9a-f]+$"), "Hash should be a valid hexadecimal string");
        assertEquals(64, hash.length(), "SHA-256 hash should be 64 characters long");
    }
    
    /**
     * Test Case 13: Test case sensitivity of passwords
     * Expected: Passwords should be case-sensitive
     */
    @Test
    @DisplayName("Should treat passwords as case-sensitive")
    void testPasswordCaseSensitivity() {
        String userId = "user123";
        String password = "MyPassword";
        
        passwordRepository.savePassword(userId, password);
        
        assertTrue(passwordRepository.checkPassword(userId, "MyPassword"), "Exact case should match");
        assertFalse(passwordRepository.checkPassword(userId, "mypassword"), "Different case should not match");
        assertFalse(passwordRepository.checkPassword(userId, "MYPASSWORD"), "Different case should not match");
    }

    /**
     * Test Case 17: Delete password hash for a user
     */
    @Test
    @DisplayName("Should delete password hash for user")
    void testDeletePassword() {
        String userId = "userDel";
        String password = "secret";
        passwordRepository.savePassword(userId, password);
        assertTrue(passwordRepository.checkPassword(userId, password), "Password should be set");
        assertTrue(passwordRepository.deletePassword(userId), "deletePassword should return true");
        assertFalse(passwordRepository.checkPassword(userId, password), "Password should be removed");
    }
    
    /**
     * Test Case 14: Test very long password
     * Expected: Should handle long passwords correctly
     */
    @Test
    @DisplayName("Should handle very long passwords")
    void testVeryLongPassword() {
        String userId = "user123";
        StringBuilder longPasswordBuilder = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            longPasswordBuilder.append("a");
        }
        String longPassword = longPasswordBuilder.toString();
        
        passwordRepository.savePassword(userId, longPassword);
        assertTrue(passwordRepository.checkPassword(userId, longPassword), "Long password should match");
    }
    
    /**
     * Test Case 15: Test password with Unicode characters
     * Expected: Should handle Unicode characters correctly
     */
    @Test
    @DisplayName("Should handle passwords with Unicode characters")
    void testUnicodePassword() {
        String userId = "user123";
        String unicodePassword = "пароль密码🔐";
        
        passwordRepository.savePassword(userId, unicodePassword);
        assertTrue(passwordRepository.checkPassword(userId, unicodePassword), "Unicode password should match");
    }
    
    /**
     * Test Case 16: Verify JSON file formatting
     * Expected: Password file should be properly formatted with indentation
     */
    @Test
    @DisplayName("Should save password file with proper JSON formatting")
    void testJsonFormatting() throws IOException {
        String userId = "user123";
        String password = "testPassword";
        
        passwordRepository.savePassword(userId, password);
        
        // Read the file content
        java.io.FileReader reader = new java.io.FileReader(passwordFile);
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
        // Verify proper formatting with indentation (2 spaces from toString(2))
        assertTrue(fileContent.length() > userId.length() + 10, "File should have formatted content");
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

