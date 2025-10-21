package internal.database;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import internal.models.Database;
import internal.models.Schema;

/**
 * Test class for Database initialization functionality
 * Tests follow TDD principles to verify database creation, loading, and error handling
 * 
 * IMPORTANT: These tests must run sequentially (not in parallel) because they all
 * use the same "database" directory name and would interfere with each other.
 */
@Execution(ExecutionMode.SAME_THREAD)
public class DatabaseTest {
    // note, TEST_DB_NAME should be the same as DATABASE in the enum.
    
    private static final String TEST_DB_NAME = "database";
    private static final String DATABASE_UPLOADS_DIR = "uploads"; // Added constant for uploads directory
    
    @TempDir
    static Path tempDir; // Changed to static to be accessible in BeforeAll
    
    private static File dbDir; // To hold the path to the database directory

    @BeforeAll
    static void setupAll() {
        // Set the database directory path once for all tests
        dbDir = tempDir.resolve(TEST_DB_NAME).toFile();
    }

    /**
     * Reset the Database singleton instance before each test
     * This is necessary to test the initialization logic multiple times
     */
    @BeforeEach
    void resetSingleton() throws Exception {
        // Clean up any existing database directory OR file BEFORE the test
        // This ensures tests start with a clean state even if previous cleanup failed
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
        
        Field instance = Database.class.getDeclaredField("instance");
        instance.setAccessible(true); // allow access to private field
        instance.set(null, null); // set it to null
    }
    
    /**
     * Clean up any test databases created during testing
     */
    @AfterEach
    void cleanup() {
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
    void testCreateNewDatabase() throws Exception {
        // Arrange: Ensure database directory doesn't exist
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
        
        assertFalse(dbDir.exists(), "Database directory should not exist before test");
        
        Database db = createDatabaseInstance(dbDir.getAbsolutePath());
        
        // Assert: Directory should now exist
        assertNotNull(db, "Database instance should not be null");
        assertTrue(dbDir.exists(), "Database directory should be created");
        assertTrue(dbDir.isDirectory(), "Database path should be a directory");
    }

    @Test
    @DisplayName("Should create all schema tables as empty json files and create the uploads directory")
    void testCreateDatabaseStructure() throws Exception {
        File uploadsDir = new File(dbDir, DATABASE_UPLOADS_DIR);

        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
        if (uploadsDir.exists()) {
            deleteDirectory(uploadsDir);
        }

        Database db = createDatabaseInstance(dbDir.getAbsolutePath());
        assertNotNull(db, "Database instance should not be null");
        assertTrue(dbDir.exists(), "Database directory should exist");
        assertTrue(dbDir.isDirectory(), "Database path should be a directory");
        
        assertTrue(uploadsDir.exists(), "Uploads directory should exist");
        assertTrue(uploadsDir.isDirectory(), "Uploads path should be a directory");

        JSONObject database = db.getDB();
        assertNotNull(database, "Database object should not be null");
        assertTrue(database.has(dbDir.getAbsolutePath()), "Database object should contain the database name as a key");
        JSONArray schemaArray = database.getJSONArray(dbDir.getAbsolutePath());
        assertEquals(3, schemaArray.length(), "Schema array should contain 3 files");
        assertEquals(Schema.USERS.tableName(), schemaArray.getString(0), "Schema array should contain users.json");
        assertEquals(Schema.SCROLLS.tableName(), schemaArray.getString(1), "Schema array should contain scrolls.json");
        assertEquals(Schema.PASSWORDS.tableName(), schemaArray.getString(2), "Schema array should contain passwords.json");
    }
    
    /**
     * Test Case 2: Database loads existing directory when it already exists
     * Expected: Should not fail and should load the existing database
     */
    @Test
    @DisplayName("Should load existing database when directory already exists")
    void testLoadExistingDatabase() throws Exception {
        if (!dbDir.exists()) {
            assertTrue(dbDir.mkdir(), "Should be able to create test database directory");
        }
        assertTrue(dbDir.exists(), "Database directory should exist before test");
        
        Database db = createDatabaseInstance(dbDir.getAbsolutePath());
        
        assertNotNull(db, "Database instance should not be null");
        assertTrue(dbDir.exists(), "Database directory should still exist");
        assertTrue(dbDir.isDirectory(), "Database path should still be a directory");
    }
    
    /**x
     * Test Case 3: Database handles case when path exists but is a file (not directory)
     * Expected: Should throw an Error
     */
    @Test
    @DisplayName("Should throw error when database path is a file instead of directory")
    void testDatabasePathIsFile() throws IOException {
        
        // BeforeEach should have cleaned up, but double-check
        assertFalse(dbDir.exists(), "Database path should not exist before creating test file");
        
        boolean created = dbDir.createNewFile();
        assertTrue(created, "Should create a file for testing");
        assertTrue(dbDir.exists() && dbDir.isFile(), "Path should be a file");
        
        // When using reflection, the Error is wrapped in InvocationTargetException
        InvocationTargetException exception = assertThrows(InvocationTargetException.class, () -> {
            createDatabaseInstance(dbDir.getAbsolutePath());
        }, "Should throw InvocationTargetException wrapping an Error when database path is a file");
        
        // Verify that the cause is an Error
        assertTrue(exception.getCause() instanceof Error, "The cause should be an Error");
        
        // Cleanup is handled by AfterEach, but clean up immediately for good measure
        dbDir.setWritable(true);
        dbDir.delete();
    }
    
    /**
     * Test Case 4: Singleton pattern ensures only one instance is created
     * Expected: Multiple calls to getInstance() should return the same instance
     */
    @Test
    @DisplayName("Should return same instance on multiple getInstance calls (Singleton)")
    void testSingletonPattern() throws Exception {
        Database db1 = createDatabaseInstance(dbDir.getAbsolutePath());
        Database db2 = Database.getInstance();
        
        // Both references should point to the same object
        assertNotNull(db1, "First instance should not be null");
        assertNotNull(db2, "Second instance should not be null");
        assertSame(db1, db2, "Both instances should be the same object");
    }
    
    /**
     * Test Case 5: loadDB loads valid schema files correctly
     * Expected: Should recognize and load expected schema files (.json)
     */
    @Test
    @DisplayName("Should load valid schema files correctly")
    void testLoadValidSchema() throws Exception {

        dbDir.mkdir();
        
        File usersFile = new File(dbDir, Schema.USERS.tableName());
        File scrollsFile = new File(dbDir, Schema.SCROLLS.tableName());
        File passwordsFile = new File(dbDir, Schema.PASSWORDS.tableName());
        
        assertTrue(usersFile.createNewFile(), "Should create users.json file");
        assertTrue(scrollsFile.createNewFile(), "Should create scrolls.json file");
        assertTrue(passwordsFile.createNewFile(), "Should create passwords.json file");
        
        Database db = createDatabaseInstance(dbDir.getAbsolutePath());
        
        assertNotNull(db, "Database instance should not be null");
        
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(dbDir.getAbsolutePath());
        
        // Check that all expected files are present
        
        boolean hasUsers = false;
        boolean hasScrolls = false;
        boolean hasPasswords = false;
        
        for (int i = 0; i < schemaArray.length(); i++) {
            File expectedF = new File(schemaArray.getString(i));
            String fileName = expectedF.getName();
            if (fileName.equals(Schema.USERS.tableName())) {
                hasUsers = true;
            } else if (fileName.equals(Schema.SCROLLS.tableName())) {
                hasScrolls = true;
            } else if (fileName.equals(Schema.PASSWORDS.tableName())) {
                hasPasswords = true;
            }
        }
        
        assertTrue(hasUsers, "Schema array should contain 'users.json'");
        assertTrue(hasScrolls, "Schema array should contain 'scrolls.json'");
        assertTrue(hasPasswords, "Schema array should contain 'passwords.json'");
    }
    
    
    /**
     * Test Case 6: loadDB handles unknown files gracefully without breaking
     * Expected: Should ignore unknown files and continue loading valid schema files
     */
    @Test
    @DisplayName("Should handle unknown files in schema directory gracefully")
    void testLoadFilesInSchemaDirectory() throws Exception {
        dbDir.mkdir();
        
        File invalidFile = new File(dbDir, "invalid_file.txt");
        invalidFile.createNewFile();
        
        File usersFile = new File(dbDir, Schema.USERS.tableName());
        usersFile.createNewFile();
        
        // Should not throw exception, should handle gracefully
        // Important if we decide in future to throw some exception - must not halt program
        Database db = createDatabaseInstance(dbDir.getAbsolutePath());
        assertNotNull(db, "Database instance should not be null");
        
        // Verify that the valid file is loaded but invalid_file.txt is ignored
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(dbDir.getAbsolutePath());
        assertEquals(1, schemaArray.length(), "Schema array should contain only the valid file, not invalid_file.txt");
        
        // Extract filename from the path stored in schemaArray
        File expectedF = new File(schemaArray.getString(0));
        assertEquals(Schema.USERS.tableName(), expectedF.getName(), "Schema array should contain users.json");
    }
    
    /**
     * Test Case 7: loadDB returns empty array when schema directory is empty
     * Expected: Should return empty JSONArray
     */
    @Test
    @DisplayName("Should return empty array when schema directory is empty")
    void testLoadEmptySchemaDirectory() throws Exception {
        dbDir.mkdir();
        
        Database db = createDatabaseInstance(dbDir.getAbsolutePath());
        
        assertNotNull(db, "Database instance should not be null");
        
        // Verify the JSON structure has an empty array
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(dbDir.getAbsolutePath());
        
        assertNotNull(schemaArray, "Schema array should not be null");
        assertEquals(0, schemaArray.length(), "Schema array should be empty");
    }
    
    /**
     * Helper method to recursively delete a directory and its contents
     * Handles potential permission issues by making files writable before deletion
     * Includes retry logic for Jenkins environment where filesystem operations may be slower
     */
    private void deleteDirectory(File directory) {
        if (!directory.exists()) {
            return;
        }
        
        // Try up to 3 times with small delays (helps with filesystem sync issues)
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                if (deleteDirectoryHelper(directory)) {
                    return; // Success!
                }
                // If not the last attempt, wait a bit before retrying
                if (attempt < 3) {
                    Thread.sleep(50); // 50ms delay
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        // Final fallback - mark for deletion on JVM exit
        if (directory.exists()) {
            System.err.println("Warning: Failed to delete after retries: " + directory.getAbsolutePath());
            markForDeletionOnExit(directory);
        }
    }
    
    /**
     * Helper that actually performs the deletion
     * Returns true if successful, false otherwise
     */
    private boolean deleteDirectoryHelper(File directory) {
        if (!directory.exists()) {
            return true;
        }
        
        // Make directory writable and executable to ensure deletion succeeds
        directory.setWritable(true);
        directory.setReadable(true);
        directory.setExecutable(true);
        
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    if (!deleteDirectoryHelper(file)) {
                        return false;
                    }
                } else {
                    // Make file writable before deleting
                    file.setWritable(true);
                    file.setReadable(true);
                    if (!file.delete()) {
                        System.err.println("Warning: Failed to delete file: " + file.getAbsolutePath());
                        return false;
                    }
                }
            }
        }
        
        if (!directory.delete()) {
            System.err.println("Warning: Failed to delete directory: " + directory.getAbsolutePath());
            return false;
        }
        
        return true;
    }
    
    /**
     * Mark file/directory tree for deletion on JVM exit
     */
    private void markForDeletionOnExit(File file) {
        if (file.isDirectory()) {
            File[] files = file.listFiles();
            if (files != null) {
                for (File child : files) {
                    markForDeletionOnExit(child);
                }
            }
        }
        file.deleteOnExit();
    }
    
    /**
     * Creates a Database instance with a custom database path
     * Uses reflection to access the private constructor
     */
    private Database createDatabaseInstance(String customPath) throws Exception {
        Constructor<Database> constructor = Database.class.getDeclaredConstructor(String.class);
        constructor.setAccessible(true);
        Database instance = constructor.newInstance(customPath);
        
        // Set this as the singleton instance
        Field instanceField = Database.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, instance);
        
        return instance;
    }
}
