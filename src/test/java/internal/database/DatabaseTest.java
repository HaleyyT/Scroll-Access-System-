package internal.database;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

/**
 * Test class for Database initialization functionality
 * Tests follow TDD principles to verify database creation, loading, and error handling
 * 
 * IMPORTANT: These tests must run sequentially (not in parallel) because they all
 * use the same "database" directory name and would interfere with each other.
 */
@Execution(ExecutionMode.SAME_THREAD)
public class DatabaseTest {
    private Path dbPath;

    @TempDir
    Path tempDir;
    
    /**
     * Reset the Database singleton instance before each test
     * This is necessary to test the initialization logic multiple times
     */
    @BeforeEach
    void resetSingleton() throws Exception {
        // Use a unique path for each test within the temp directory
        dbPath = tempDir.resolve("database");

        // Use reflection to set the database path before getInstance() is called
        Field dbNameField = Database.class.getDeclaredField("DATABASE_NAME");
        dbNameField.setAccessible(true);
        dbNameField.set(null, dbPath.toString());

        // Clean up any existing database directory OR file BEFORE the test
        // This ensures tests start with a clean state even if previous cleanup failed
        File dbFile = dbPath.toFile();
        if (dbFile.exists()) {
            if (dbFile.isFile()) {
                dbFile.setWritable(true);
                dbFile.delete();
            } else {
                deleteDirectory(dbFile);
            }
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
        File dbFile = dbPath.toFile();
        if (dbFile.exists()) {
            if (dbFile.isFile()) {
                dbFile.setWritable(true);
                boolean deleted = dbFile.delete();
                if (!deleted) {
                    System.err.println("Warning: Failed to delete test file in cleanup: " + dbFile.getAbsolutePath());
                }
            } else {
                deleteDirectory(dbFile);
            }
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
        File dbDir = dbPath.toFile();
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
        
        // Enhanced diagnostic message
        String cleanupDebug = String.format(
            "Database directory should not exist before test. Debug info - dbDir.exists(): %s, dbDir.getAbsolutePath(): %s, parent.canWrite(): %s",
            dbDir.exists(), dbDir.getAbsolutePath(), dbDir.getParentFile() != null ? dbDir.getParentFile().canWrite() : "null"
        );
        assertFalse(dbDir.exists(), cleanupDebug);
        
        Database db = Database.getInstance();
        
        // Assert: Directory should now exist
        assertNotNull(db, "Database instance should not be null");
        assertTrue(dbDir.exists(), "Database directory should be created");
        assertTrue(dbDir.isDirectory(), "Database path should be a directory");
        deleteDirectory(dbDir);

    }

    @Test
    @DisplayName("Should create all schema tables as empty json files and create the uploads directory")
    void testCreateDatabaseStructure() {
        File dbDir = dbPath.toFile();
        File uploadsDir = new File(dbDir, "uploads");

        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
        if (uploadsDir.exists()) {
            deleteDirectory(uploadsDir);
        }

        Database db = Database.getInstance();
        assertNotNull(db, "Database instance should not be null");
        assertTrue(dbDir.exists(), "Database directory should exist");
        assertTrue(dbDir.isDirectory(), "Database path should be a directory");
        
        // Enhanced diagnostic message
        String uploadsDebug = String.format(
            "Uploads directory should exist. Debug info - dbDir.canWrite(): %s, dbDir.canRead(): %s, uploadsDir.getAbsolutePath(): %s, uploadsDir.exists(): %s",
            dbDir.canWrite(), dbDir.canRead(), uploadsDir.getAbsolutePath(), uploadsDir.exists()
        );
        assertTrue(uploadsDir.exists(), uploadsDebug);
        assertTrue(uploadsDir.isDirectory(), "Uploads path should be a directory");

        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(dbPath.getFileName().toString());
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
    void testLoadExistingDatabase() {
        File dbDir = dbPath.toFile();
        if (!dbDir.exists()) {
            assertTrue(dbDir.mkdir(), "Should be able to create test database directory");
        }
        assertTrue(dbDir.exists(), "Database directory should exist before test");
        
        Database db = Database.getInstance();
        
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
        File dbFile = dbPath.toFile();
        
        // BeforeEach should have cleaned up, but double-check
        assertFalse(dbFile.exists(), "Database path should not exist before creating test file");
        
        // Enhanced diagnostic message with permission info
        File parentDir = dbFile.getParentFile();
        String createDebug = String.format(
            "Should create a file for testing. Debug info - parent: %s, dbFile.getAbsolutePath(): %s, canCreateFile: %s",
            parentDir != null ? parentDir.getAbsolutePath() : "null (relative path)", 
            dbFile.getAbsolutePath(),
            parentDir != null ? parentDir.canWrite() : "working dir should be writable"
        );
        
        boolean created = dbFile.createNewFile();
        assertTrue(created, createDebug);
        assertTrue(dbFile.exists() && dbFile.isFile(), "Path should be a file");
        
        assertThrows(Error.class, () -> {
            Database.getInstance();
        }, "Should throw Error when database path is a file");
        
        // Cleanup is handled by AfterEach, but clean up immediately for good measure
        dbFile.setWritable(true);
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
     * Test Case 5: loadDB loads valid schema files correctly
     * Expected: Should recognize and load expected schema files (.json)
     */
    @Test
    @DisplayName("Should load valid schema files correctly")
    void testLoadValidSchema() throws Exception {

        File schemaDir = dbPath.toFile();
        schemaDir.mkdir();
        
        File usersFile = new File(schemaDir, Schema.USERS.tableName());
        File scrollsFile = new File(schemaDir, Schema.SCROLLS.tableName());
        File passwordsFile = new File(schemaDir, Schema.PASSWORDS.tableName());
        
        assertTrue(usersFile.createNewFile(), "Should create users.json file");
        assertTrue(scrollsFile.createNewFile(), "Should create scrolls.json file");
        assertTrue(passwordsFile.createNewFile(), "Should create passwords.json file");
        
        Database db = Database.getInstance();
        
        assertNotNull(db, "Database instance should not be null");
        
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(dbPath.getFileName().toString());
        
        // Check that all expected files are present
        
        boolean hasUsers = false;
        boolean hasScrolls = false;
        boolean hasPasswords = false;
        
        for (int i = 0; i < schemaArray.length(); i++) {
            String fileName = schemaArray.getString(i);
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
        deleteDirectory(schemaDir);
    }
    
    
    /**
     * Test Case 6: loadDB handles unknown files gracefully without breaking
     * Expected: Should ignore unknown files and continue loading valid schema files
     */
    @Test
    @DisplayName("Should handle unknown files in schema directory gracefully")
    void testLoadFilesInSchemaDirectory() throws Exception {
        File schemaDir = dbPath.toFile();
        schemaDir.mkdir();
        
        File invalidFile = new File(schemaDir, "invalid_file.txt");
        invalidFile.createNewFile();
        
        File usersFile = new File(schemaDir, Schema.USERS.tableName());
        usersFile.createNewFile();
        
        // Should not throw exception, should handle gracefully
        // Important if we decide in future to throw some exception - must not halt program
        Database db = Database.getInstance();
        assertNotNull(db, "Database instance should not be null");
        
        // Verify that the valid file is loaded but invalid_file.txt is ignored
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(dbPath.getFileName().toString());
        assertEquals(1, schemaArray.length(), "Schema array should contain only the valid file, not invalid_file.txt");
        assertEquals(Schema.USERS.tableName(), schemaArray.getString(0), "Schema array should contain users.json");
        deleteDirectory(schemaDir);
    }
    
    /**
     * Test Case 7: loadDB returns empty array when schema directory is empty
     * Expected: Should return empty JSONArray
     */
    @Test
    @DisplayName("Should return empty array when schema directory is empty")
    void testLoadEmptySchemaDirectory() throws Exception {
        File schemaDir = dbPath.toFile();
        schemaDir.mkdir();
        
        Database db = Database.getInstance();
        
        assertNotNull(db, "Database instance should not be null");
        
        // Verify the JSON structure has an empty array
        JSONObject database = db.getDB();
        JSONArray schemaArray = database.getJSONArray(dbPath.getFileName().toString());
        
        assertNotNull(schemaArray, "Schema array should not be null");
        assertEquals(0, schemaArray.length(), "Schema array should be empty");
        deleteDirectory(schemaDir);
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
}
