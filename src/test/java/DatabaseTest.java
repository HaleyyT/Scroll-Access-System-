import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.lang.reflect.Field;
import org.json.JSONArray;
import org.json.JSONObject;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for Database initialization functionality
 * Tests follow TDD principles to verify database creation, loading, and error handling
 */
public class DatabaseTest {
    
    private static final String TEST_DB_NAME = "database";
    
    @TempDir
    Path tempDir;
    
    /**
     * Reset the Database singleton instance before each test
     * This is necessary to test the initialization logic multiple times
     */
    @BeforeEach
    void resetSingleton() throws Exception {
        Field instance = Database.class.getDeclaredField("instance");
        instance.setAccessible(true); // allow access to private field
        instance.set(null, null); // set it to null
    }
    
    /**
     * Clean up any test databases created during testing
     */
    @AfterEach
    void cleanup() {
        File dbDir = new File(TEST_DB_NAME);
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
    }
    
    /**
     * Test Case 1: Database creates a new directory when it doesn't exist
     * Expected: Directory should be created successfully
     */
    @Test
    @DisplayName("Should create new database directory when it doesn't exist")
    void testCreateNewDatabase() {
        // Arrange: Ensure database directory doesn't exist
        File dbDir = new File(TEST_DB_NAME);
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
        assertFalse(dbDir.exists(), "Database directory should not exist before test");
        
        Database db = Database.getInstance();
        
        // Assert: Directory should now exist
        assertNotNull(db, "Database instance should not be null");
        assertTrue(dbDir.exists(), "Database directory should be created");
        assertTrue(dbDir.isDirectory(), "Database path should be a directory");
    }
    
    /**
     * Test Case 2: Database loads existing directory when it already exists
     * Expected: Should not fail and should load the existing database
     */
    @Test
    @DisplayName("Should load existing database when directory already exists")
    void testLoadExistingDatabase() {
        File dbDir = new File(TEST_DB_NAME);
        if (!dbDir.exists()) {
            assertTrue(dbDir.mkdir(), "Should be able to create test database directory");
        }
        assertTrue(dbDir.exists(), "Database directory should exist before test");
        
        Database db = Database.getInstance();
        
        assertNotNull(db, "Database instance should not be null");
        assertTrue(dbDir.exists(), "Database directory should still exist");
        assertTrue(dbDir.isDirectory(), "Database path should still be a directory");
    }
    
    /**
     * Test Case 3: Database handles case when path exists but is a file (not directory)
     * Expected: Should throw an Error
     */
    @Test
    @DisplayName("Should throw error when database path is a file instead of directory")
    void testDatabasePathIsFile() throws IOException {
        File dbFile = new File(TEST_DB_NAME);
        if (dbFile.exists()) {
            dbFile.delete();
        }
        assertTrue(dbFile.createNewFile(), "Should create a file for testing");
        assertTrue(dbFile.exists() && dbFile.isFile(), "Path should be a file");
        
        assertThrows(Error.class, () -> {
            Database.getInstance();
        }, "Should throw Error when database path is a file");
        
        dbFile.delete();
    }
    
    /**
     * Test Case 4: Singleton pattern ensures only one instance is created
     * Expected: Multiple calls to getInstance() should return the same instance
     */
    @Test
    @DisplayName("Should return same instance on multiple getInstance calls (Singleton)")
    void testSingletonPattern() {
        Database db1 = Database.getInstance();
        Database db2 = Database.getInstance();
        
        // Both references should point to the same object
        assertNotNull(db1, "First instance should not be null");
        assertNotNull(db2, "Second instance should not be null");
        assertSame(db1, db2, "Both instances should be the same object");
    }
    
    /**
     * Test Case 5: loadDB loads valid schema directories correctly
     * Expected: Should recognize and load expected schema directories
     */
    @Test
    @DisplayName("Should load valid schema directories correctly")
    void testLoadValidSchema() throws Exception {

        File schemaDir = new File(TEST_DB_NAME);
        schemaDir.mkdir();
        
        File userAccountDir = new File(schemaDir, "user_account");
        File accountPasswordDir = new File(schemaDir, "account_password");
        File accountUploadDir = new File(schemaDir, "account_upload");
        
        assertTrue(userAccountDir.mkdir(), "Should create user_account directory");
        assertTrue(accountPasswordDir.mkdir(), "Should create account_password directory");
        assertTrue(accountUploadDir.mkdir(), "Should create account_upload directory");
        
        Database db = Database.getInstance();
        
        assertNotNull(db, "Database instance should not be null");
        
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(TEST_DB_NAME);
        
        // Check that all expected directories are present
        assertTrue(schemaArray.length() >= 3, "Schema array should contain at least 3 directories");
        
        boolean hasUserAccount = false;
        boolean hasAccountPassword = false;
        boolean hasAccountUpload = false;
        
        for (int i = 0; i < schemaArray.length(); i++) {
            String dirName = schemaArray.getString(i);
            switch (dirName) {
                case "user_account":
                    hasUserAccount = true;
                    break;
                case "account_password":
                    hasAccountPassword = true;
                    break;
                case "account_upload":
                    hasAccountUpload = true;
                    break;
            }
        }
        
        assertTrue(hasUserAccount, "Schema array should contain 'user_account'");
        assertTrue(hasAccountPassword, "Schema array should contain 'account_password'");
        assertTrue(hasAccountUpload, "Schema array should contain 'account_upload'");

    }
    
    
    /**
     * Test Case 6: loadDB handles files gracefully without breaking
     * Expected: Should ignore files and continue loading directories
     */
    @Test
    @DisplayName("Should handle files in schema directory gracefully")
    void testLoadFilesInSchemaDirectory() throws Exception {
        File schemaDir = new File(TEST_DB_NAME);
        schemaDir.mkdir();
        
        File invalidFile = new File(schemaDir, "invalid_file.txt");
        invalidFile.createNewFile();
        
        File userAccountDir = new File(schemaDir, "user_account");
        userAccountDir.mkdir();
        
        // Should not throw exception, should handle gracefully
        // Important if we decide in future to throw some exception - must not halt program
        Database db = Database.getInstance();
        assertNotNull(db, "Database instance should not be null");
        
        // Verify that the valid directory is loaded but the file is ignored
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(TEST_DB_NAME);
        
        assertEquals(1, schemaArray.length(), "Schema array should contain only the directory, not the file");
        assertEquals("user_account", schemaArray.getString(0), "Schema array should contain user_account");
    }
    
    /**
     * Test Case 7: loadDB returns empty array when schema directory is empty
     * Expected: Should return empty JSONArray
     */
    @Test
    @DisplayName("Should return empty array when schema directory is empty")
    void testLoadEmptySchemaDirectory() throws Exception {
        File schemaDir = new File(TEST_DB_NAME);
        schemaDir.mkdir();
        
        Database db = Database.getInstance();
        
        assertNotNull(db, "Database instance should not be null");
        
        // Verify the JSON structure has an empty array
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(TEST_DB_NAME);
        
        assertNotNull(schemaArray, "Schema array should not be null");
        assertEquals(0, schemaArray.length(), "Schema array should be empty");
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
