package io;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Path;

import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import internal.models.Database;

/**
 * Test class for Database initialization functionality
 * Tests follow TDD principles to verify database creation, loading, and error handling
 */
public class ReadTest {
    // note, TEST_DB_NAME should be the same as DATABASE in the enum.
    
    private static final String TEST_DB_NAME = "database";
    
    @TempDir
    Path tempDir;
    
    /**
     * Reset the Database singleton instance before each test
     * This is necessary to test the initialization logic multiple times
     */
    @BeforeEach
    @SuppressWarnings("unused")
    void resetSingleton() throws Exception {
        Field instance = Database.class.getDeclaredField("instance");
        instance.setAccessible(true); // allow access to private field
        instance.set(null, null); // set it to null
    }
    
    /**
     * Clean up any test databases created during testing
     */
    @AfterEach
    @SuppressWarnings("unused")
    void cleanup() {
        File dbDir = new File(TEST_DB_NAME);
        if (dbDir.exists()) {
            deleteDirectory(dbDir);
        }
    }
    
    /** Test 1:
     * 
     * <br>test {@code read} method, retrieve entire user table</br>
     * 
     * Performs the SQL-like operation: SELECT * FROM user
     */
    @Test
    void testReadTable() {
        Database db = Database.getInstance();
        JSONObject fileStructure = db.getDB();
        String root = (String) fileStructure.get("root");
        assertEquals(root, "database");

        // FileWriter writer = new FileWriter(null)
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
