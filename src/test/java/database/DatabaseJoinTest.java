package database;

import org.junit.jupiter.api.*;
import internal.models.Database;
import internal.models.Schema;
import internal.query.JoinRequest;
import internal.query.Response;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test class for Database innerJoin() method
 * Tests basic joins, joins with filters, field selection, and edge cases
 * Each test uses a fresh database instance in test-database-join/ directory
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DatabaseJoinTest {
    
    private static final String TEST_DB_PATH = "test-database-join";
    private Database db;
    
    /**
     * Reset singleton and clean up test database before each test
     */
    @BeforeEach
    void setUp() throws Exception {
        // Reset singleton instance
        resetSingleton();
        
        // Clean up any existing test database
        File testDbDir = new File(TEST_DB_PATH);
        if (testDbDir.exists()) {
            deleteDirectory(testDbDir);
        }
        
        // Create a fresh database instance using the private constructor with custom path
        db = createDatabaseInstance(TEST_DB_PATH);
    }
    
    /**
     * Clean up test database after each test
     */
    @AfterEach
    void tearDown() {
        File testDbDir = new File(TEST_DB_PATH);
        if (testDbDir.exists()) {
            deleteDirectory(testDbDir);
        }
    }
    
    // ============= Test Cases: Basic Inner Join =============
    
    @Test
    @Order(1)
    @DisplayName("Should perform basic inner join between users and scrolls")
    void testBasicInnerJoin() throws IOException {
        // Arrange: Create users and scrolls tables
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe")
            .put("email", "john@example.com"));
        usersData.put("u2", new JSONObject()
            .put("user_id", "u2")
            .put("username", "jane_smith")
            .put("email", "jane@example.com"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_id", "s1")
            .put("scroll_name", "Ancient Scroll"));
        scrollsData.put("s2", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_id", "s2")
            .put("scroll_name", "Modern Scroll"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Join should succeed");
        assertNotNull(response.getDataArray(), "Should return array");
        assertEquals(2, response.getDataArray().length(), 
            "Should return 2 joined records (2 scrolls for u1)");
        
        // Verify joined record contains fields from both tables
        JSONObject firstRecord = response.getDataArray().getJSONObject(0);
        assertTrue(firstRecord.has("username"), "Should have username from users table");
        assertTrue(firstRecord.has("scroll_name"), "Should have scroll_name from scrolls table");
        assertEquals("john_doe", firstRecord.getString("username"));
    }
    
    @Test
    @Order(2)
    @DisplayName("Should return empty result when no matching records")
    void testInnerJoinNoMatches() throws IOException {
        // Arrange: Create users and scrolls with no matching user_ids
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u999")  // No matching user
            .put("scroll_name", "Orphan Scroll"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Join with no matches should return false");
        assertTrue(response.getMessage().contains("No matching records"), 
            "Message should indicate no matches");
    }
    
    @Test
    @Order(3)
    @DisplayName("Should handle multiple matching records correctly")
    void testInnerJoinMultipleMatches() throws IOException {
        // Arrange: One user with multiple scrolls
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "prolific_user"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "Scroll 1"));
        scrollsData.put("s2", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "Scroll 2"));
        scrollsData.put("s3", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "Scroll 3"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertTrue(response.isSuccess());
        assertEquals(3, response.getDataArray().length(), 
            "Should return 3 records for 3 scrolls by same user");
    }
    
    // ============= Test Cases: Join with Filters (WHERE clause) =============
    
    @Test
    @Order(4)
    @DisplayName("Should apply filters correctly - the main use case")
    void testInnerJoinWithFilter_CoolScroll() throws IOException {
        // Arrange: The specific use case from requirements
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe"));
        usersData.put("u2", new JSONObject()
            .put("user_id", "u2")
            .put("username", "jane_smith"));
        usersData.put("u3", new JSONObject()
            .put("user_id", "u3")
            .put("username", "bob_jones"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "coolScroll"));
        scrollsData.put("s2", new JSONObject()
            .put("user_id", "u2")
            .put("scroll_name", "coolScroll"));
        scrollsData.put("s3", new JSONObject()
            .put("user_id", "u3")
            .put("scroll_name", "otherScroll"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id")
            .filters(new JSONObject().put("scroll_name", "coolScroll"));
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Join with filters should succeed");
        assertEquals(2, response.getDataArray().length(), 
            "Should return only users who uploaded 'coolScroll'");
        
        // Verify both records have scroll_name = "coolScroll"
        for (int i = 0; i < response.getDataArray().length(); i++) {
            JSONObject record = response.getDataArray().getJSONObject(i);
            assertEquals("coolScroll", record.getString("scroll_name"));
        }
    }
    
    @Test
    @Order(5)
    @DisplayName("Should apply multiple filters correctly")
    void testInnerJoinWithMultipleFilters() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe")
            .put("user_type", "admin"));
        usersData.put("u2", new JSONObject()
            .put("user_id", "u2")
            .put("username", "jane_smith")
            .put("user_type", "customer"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "AdminScroll")
            .put("category", "official"));
        scrollsData.put("s2", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "TestScroll")
            .put("category", "test"));
        scrollsData.put("s3", new JSONObject()
            .put("user_id", "u2")
            .put("scroll_name", "UserScroll")
            .put("category", "official"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id")
            .filters(new JSONObject()
                .put("user_type", "admin")
                .put("category", "official"));
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertTrue(response.isSuccess());
        assertEquals(1, response.getDataArray().length(), 
            "Should return only records matching both filters");
        
        JSONObject record = response.getDataArray().getJSONObject(0);
        assertEquals("admin", record.getString("user_type"));
        assertEquals("official", record.getString("category"));
    }
    
    @Test
    @Order(6)
    @DisplayName("Should return empty when filters match no records")
    void testInnerJoinWithNonMatchingFilters() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "ExistingScroll"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id")
            .filters(new JSONObject().put("scroll_name", "NonExistentScroll"));
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Should fail when filters match nothing");
    }
    
    // ============= Test Cases: Field Selection (SELECT clause) =============
    
    @Test
    @Order(7)
    @DisplayName("Should select only specified fields")
    void testInnerJoinWithFieldSelection() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe")
            .put("email", "john@example.com")
            .put("phone_number", "123-456-7890"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "TestScroll")
            .put("upload_date", "2024-01-01"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id")
            .select(new JSONArray().put("username"));
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertTrue(response.isSuccess());
        JSONObject record = response.getDataArray().getJSONObject(0);
        
        assertTrue(record.has("username"), "Should have selected field");
        assertFalse(record.has("email"), "Should not have non-selected fields");
        assertFalse(record.has("phone_number"), "Should not have non-selected fields");
        assertFalse(record.has("scroll_name"), "Should not have non-selected fields");
        
        assertEquals("john_doe", record.getString("username"));
    }
    
    @Test
    @Order(8)
    @DisplayName("Should select multiple specified fields")
    void testInnerJoinWithMultipleFieldSelection() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe")
            .put("email", "john@example.com"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "TestScroll"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id")
            .select(new JSONArray().put("username").put("email").put("scroll_name"));
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertTrue(response.isSuccess());
        JSONObject record = response.getDataArray().getJSONObject(0);
        
        assertTrue(record.has("username"));
        assertTrue(record.has("email"));
        assertTrue(record.has("scroll_name"));
        assertFalse(record.has("user_id"), "Should not have non-selected field");
    }
    
    @Test
    @Order(9)
    @DisplayName("Should handle filters and field selection together")
    void testInnerJoinWithFiltersAndSelection() throws IOException {
        // Arrange: The complete use case
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe")
            .put("email", "john@example.com"));
        usersData.put("u2", new JSONObject()
            .put("user_id", "u2")
            .put("username", "jane_smith")
            .put("email", "jane@example.com"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "coolScroll"));
        scrollsData.put("s2", new JSONObject()
            .put("user_id", "u2")
            .put("scroll_name", "otherScroll"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id")
            .filters(new JSONObject().put("scroll_name", "coolScroll"))
            .select(new JSONArray().put("username"));
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertTrue(response.isSuccess());
        assertEquals(1, response.getDataArray().length());
        
        JSONObject record = response.getDataArray().getJSONObject(0);
        assertEquals("john_doe", record.getString("username"));
        assertFalse(record.has("email"));
        assertFalse(record.has("scroll_name"));
    }
    
    // ============= Test Cases: Edge Cases and Error Handling =============
    
    @Test
    @Order(10)
    @DisplayName("Should fail when JoinRequest is null")
    void testInnerJoinNullRequest() {
        // Act
        Response response = db.innerJoin(null);
        
        // Assert
        assertNotNull(response);
        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("cannot be null"));
    }
    
    @Test
    @Order(11)
    @DisplayName("Should fail when join condition is missing")
    void testInnerJoinMissingJoinCondition() throws IOException {
        // Arrange
        writeTableData(Schema.USERS.tableName(), new JSONObject());
        writeTableData(Schema.SCROLLS.tableName(), new JSONObject());
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json");
        // Note: .on() not called, so joinCondition is null
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("Join condition is required"));
    }
    
    @Test
    @Order(12)
    @DisplayName("Should fail when left table doesn't exist")
    void testInnerJoinNonExistentLeftTable() {
        // Arrange
        JoinRequest request = new JoinRequest("nonexistent.json", "scroll.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("does not exist in schema"));
    }
    
    @Test
    @Order(13)
    @DisplayName("Should fail when right table doesn't exist")
    void testInnerJoinNonExistentRightTable() {
        // Arrange
        JoinRequest request = new JoinRequest("user.json", "nonexistent.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("does not exist in schema"));
    }
    
    @Test
    @Order(14)
    @DisplayName("Should handle empty left table")
    void testInnerJoinEmptyLeftTable() throws IOException {
        // Arrange
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "Scroll"));
        
        writeTableData(Schema.USERS.tableName(), new JSONObject());  // Empty
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Join with empty left table should return no results");
    }
    
    @Test
    @Order(15)
    @DisplayName("Should handle empty right table")
    void testInnerJoinEmptyRightTable() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), new JSONObject());  // Empty
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Join with empty right table should return no results");
    }
    
    @Test
    @Order(16)
    @DisplayName("Should handle missing join field in left table")
    void testInnerJoinMissingLeftJoinField() throws IOException {
        // Arrange: user record missing user_id field
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "john_doe"));  // Missing user_id
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "Scroll"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Should handle missing join field gracefully");
    }
    
    @Test
    @Order(17)
    @DisplayName("Should handle missing join field in right table")
    void testInnerJoinMissingRightJoinField() throws IOException {
        // Arrange: scroll record missing user_id field
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("scroll_name", "Scroll"));  // Missing user_id
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id");
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Should handle missing join field gracefully");
    }
    
    @Test
    @Order(18)
    @DisplayName("Should handle selecting non-existent field")
    void testInnerJoinSelectNonExistentField() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("user_id", "u1")
            .put("username", "john_doe"));
        
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_name", "Scroll"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        JoinRequest request = new JoinRequest("user.json", "scroll.json")
            .on("user_id", "user_id")
            .select(new JSONArray().put("nonexistent_field"));
        
        // Act
        Response response = db.innerJoin(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Join should succeed");
        JSONObject record = response.getDataArray().getJSONObject(0);
        assertFalse(record.has("nonexistent_field"), 
            "Non-existent field should not be in result");
        assertEquals(0, record.length(), "Result should be empty when selecting non-existent field");
    }
    
    // ============= Helper Methods =============
    
    /**
     * Creates a Database instance with a custom database path
     * Uses reflection to access the private constructor
     */
    private Database createDatabaseInstance(String customPath) throws Exception {
        Constructor<Database> constructor = Database.class.getDeclaredConstructor(String.class);
        constructor.setAccessible(true);
        return constructor.newInstance(customPath);
    }
    
    /**
     * Resets the Database singleton instance using reflection
     */
    private void resetSingleton() throws Exception {
        Field instance = Database.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);
    }
    
    /**
     * Helper method to write test data to a table file
     */
    private void writeTableData(String tableName, JSONObject data) throws IOException {
        File tableFile = new File(TEST_DB_PATH, tableName);
        FileWriter writer = new FileWriter(tableFile);
        writer.write(data.toString(2));
        writer.close();
    }
    
    /**
     * Recursively deletes a directory and all its contents
     */
    private void deleteDirectory(File directory) {
        if (directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteDirectory(file);
                }
            }
        }
        directory.delete();
    }
}

