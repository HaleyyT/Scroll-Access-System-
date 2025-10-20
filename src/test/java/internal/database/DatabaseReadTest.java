package internal.database;

import org.junit.jupiter.api.*;
import internal.models.Database;
import internal.models.Schema;
import internal.query.Request;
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
 * Comprehensive test class for Database read() method
 * Tests all query types: read all, read by primary key(s), read by filters
 * Each test uses a fresh database instance in test-database/ directory
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DatabaseReadTest {
    
    private static final String TEST_DB_PATH = "test-database";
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
    
    // ============= Test Cases: Read All Records =============
    
    @Test
    @Order(1)
    @DisplayName("Should return empty data when reading from empty table")
    void testReadAllFromEmptyTable() {
        // Arrange: Table exists but is empty
        Request request = new Request(Schema.USERS.tableName());
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Reading from empty table should succeed");
        assertNotNull(response.getData(), "Data should not be null");
        assertEquals(0, response.getData().length(), "Empty table should return empty JSONObject");
    }
    
    @Test
    @Order(2)
    @DisplayName("Should return all records when no filters or keys specified")
    void testReadAllRecords() throws IOException {
        // Arrange: Populate table with test data
        JSONObject usersData = new JSONObject();
        usersData.put("1", new JSONObject()
            .put("username", "john_doe")
            .put("email", "john@example.com")
            .put("user_type", "customer"));
        usersData.put("2", new JSONObject()
            .put("username", "jane_smith")
            .put("email", "jane@example.com")
            .put("user_type", "admin"));
        usersData.put("3", new JSONObject()
            .put("username", "bob_jones")
            .put("email", "bob@example.com")
            .put("user_type", "customer"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName());
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Read should succeed");
        assertNotNull(response.getData(), "Data should not be null");
        assertEquals(3, response.getData().length(), "Should return all 3 records");
        assertTrue(response.getData().has("1"), "Should contain user with id 1");
        assertTrue(response.getData().has("2"), "Should contain user with id 2");
        assertTrue(response.getData().has("3"), "Should contain user with id 3");
    }
    
    // ============= Test Cases: Read by Single Primary Key =============
    
    @Test
    @Order(3)
    @DisplayName("Should return single record when searching by user ID attribute")
    void testReadBySinglePrimaryKey_Found() throws IOException {
        // Arrange: Store user_id as an attribute in the records
        JSONObject usersData = new JSONObject();
        usersData.put("1", new JSONObject()
            .put("user_id", "user123")
            .put("username", "john_doe")
            .put("email", "john@example.com")
            .put("full_name", "John Doe")
            .put("user_type", "customer"));
        usersData.put("2", new JSONObject()
            .put("user_id", "user456")
            .put("username", "jane_smith")
            .put("email", "jane@example.com")
            .put("full_name", "Jane Smith")
            .put("user_type", "admin"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        // Using .keys() which now works like .filters() for consistency
        Request request = new Request(Schema.USERS.tableName())
            .keys(new JSONObject().put("user_id", "user123"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Read should succeed");
        assertNotNull(response.getDataArray(), "Should return array");
        assertEquals(1, response.getDataArray().length(), "Should find exactly 1 record");
        
        JSONObject foundRecord = response.getDataArray().getJSONObject(0);
        assertEquals("user123", foundRecord.getString("user_id"));
        assertEquals("john_doe", foundRecord.getString("username"));
        assertEquals("john@example.com", foundRecord.getString("email"));
        assertEquals("John Doe", foundRecord.getString("full_name"));
    }
    
    @Test
    @Order(4)
    @DisplayName("Should return failure when searching by non-existent user ID")
    void testReadBySinglePrimaryKey_NotFound() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("1", new JSONObject()
            .put("user_id", "user123")
            .put("username", "john_doe")
            .put("email", "john@example.com"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .keys(new JSONObject().put("user_id", "user999"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Read should fail for non-existent ID");
        assertFalse(response.hasData(), "Should not have data");
        assertTrue(response.getMessage().contains("No records found"), 
            "Error message should indicate record not found");
    }
    
    @Test
    @Order(5)
    @DisplayName("Should handle empty string as user ID attribute value")
    void testReadByEmptyPrimaryKey() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("1", new JSONObject()
            .put("user_id", "")
            .put("username", "empty_id_user")
            .put("email", "empty@example.com"));
        usersData.put("2", new JSONObject()
            .put("user_id", "user123")
            .put("username", "john_doe")
            .put("email", "john@example.com"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .keys(new JSONObject().put("user_id", ""));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Read should succeed for empty string ID");
        assertEquals(1, response.getDataArray().length(), "Should find 1 record");
        assertEquals("empty_id_user", response.getDataArray().getJSONObject(0).getString("username"));
    }
    
    // ============= Test Cases: Read by Composite Keys =============
    
    @Test
    @Order(6)
    @DisplayName("Should return records matching composite primary keys")
    void testReadByCompositeKeys_Found() throws IOException {
        // Arrange: Create user_scroll table with composite keys
        JSONObject scrollData = new JSONObject();
        scrollData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_id", "s100")
            .put("scroll_name", "Ancient Scroll")
            .put("upload_date", "2024-01-01"));
        scrollData.put("s2", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_id", "s200")
            .put("scroll_name", "Modern Scroll")
            .put("upload_date", "2024-01-02"));
        scrollData.put("s3", new JSONObject()
            .put("user_id", "u2")
            .put("scroll_id", "s100")
            .put("scroll_name", "Another Scroll")
            .put("upload_date", "2024-01-03"));
        
        writeTableData(Schema.SCROLLS.tableName(), scrollData);
        
        Request request = new Request(Schema.SCROLLS.tableName())
            .keys(new JSONObject()
                .put("user_id", "u1")
                .put("scroll_id", "s100"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Read should succeed");
        assertNotNull(response.getDataArray(), "Should return array for composite key query");
        assertEquals(1, response.getDataArray().length(), 
            "Should return exactly 1 record matching both keys");
        
        JSONObject foundRecord = response.getDataArray().getJSONObject(0);
        assertEquals("u1", foundRecord.getString("user_id"));
        assertEquals("s100", foundRecord.getString("scroll_id"));
        assertEquals("Ancient Scroll", foundRecord.getString("scroll_name"));
    }
    
    @Test
    @Order(7)
    @DisplayName("Should return failure when composite keys don't match any record")
    void testReadByCompositeKeys_NotFound() throws IOException {
        // Arrange
        JSONObject scrollData = new JSONObject();
        scrollData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_id", "s100")
            .put("scroll_name", "Ancient Scroll"));
        
        writeTableData(Schema.SCROLLS.tableName(), scrollData);
        
        Request request = new Request(Schema.SCROLLS.tableName())
            .keys(new JSONObject()
                .put("user_id", "u999")
                .put("scroll_id", "s999"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Read should fail when keys don't match");
        assertFalse(response.hasData(), "Should not have data");
    }
    
    @Test
    @Order(8)
    @DisplayName("Should use filters to find multiple records by attribute match")
    void testReadByAttributeUsingFilters() throws IOException {
        // Arrange
        JSONObject scrollData = new JSONObject();
        scrollData.put("s1", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_id", "s100")
            .put("scroll_name", "Scroll 1"));
        scrollData.put("s2", new JSONObject()
            .put("user_id", "u1")
            .put("scroll_id", "s200")
            .put("scroll_name", "Scroll 2"));
        scrollData.put("s3", new JSONObject()
            .put("user_id", "u2")
            .put("scroll_id", "s100")
            .put("scroll_name", "Scroll 3"));
        
        writeTableData(Schema.SCROLLS.tableName(), scrollData);
        
        // Note: .keys() is for primary key lookup (the JSONObject key)
        // For searching by attributes, use .filters()
        Request request = new Request(Schema.SCROLLS.tableName())
            .filters(new JSONObject().put("user_id", "u1"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Read should succeed");
        assertNotNull(response.getDataArray(), "Should return array for filter query");
        assertEquals(2, response.getDataArray().length(), 
            "Should find 2 records with user_id = u1");
        
        // Verify both records have user_id = "u1"
        for (int i = 0; i < response.getDataArray().length(); i++) {
            JSONObject record = response.getDataArray().getJSONObject(i);
            assertEquals("u1", record.getString("user_id"));
        }
    }
    
    // ============= Test Cases: Read by Filters =============
    
    @Test
    @Order(9)
    @DisplayName("Should return all records matching single filter")
    void testReadBySingleFilter() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "john_doe")
            .put("user_type", "customer"));
        usersData.put("u2", new JSONObject()
            .put("username", "jane_smith")
            .put("user_type", "admin"));
        usersData.put("u3", new JSONObject()
            .put("username", "bob_jones")
            .put("user_type", "customer"));
        usersData.put("u4", new JSONObject()
            .put("username", "alice_wonder")
            .put("user_type", "customer"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("user_type", "customer"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Read should succeed");
        assertNotNull(response.getDataArray(), "Should return array for filter query");
        assertEquals(3, response.getDataArray().length(), 
            "Should return 3 customers");
        
        // Verify all returned records have user_type = "customer"
        for (int i = 0; i < response.getDataArray().length(); i++) {
            JSONObject record = response.getDataArray().getJSONObject(i);
            assertEquals("customer", record.getString("user_type"),
                "All returned records should be customers");
        }
    }
    
    @Test
    @Order(10)
    @DisplayName("Should return records matching multiple filters (AND logic)")
    void testReadByMultipleFilters() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "john_doe")
            .put("user_type", "customer")
            .put("email", "john@example.com")
            .put("status", "active"));
        usersData.put("u2", new JSONObject()
            .put("username", "jane_smith")
            .put("user_type", "customer")
            .put("email", "jane@example.com")
            .put("status", "inactive"));
        usersData.put("u3", new JSONObject()
            .put("username", "bob_jones")
            .put("user_type", "admin")
            .put("email", "bob@example.com")
            .put("status", "active"));
        usersData.put("u4", new JSONObject()
            .put("username", "alice_wonder")
            .put("user_type", "customer")
            .put("email", "alice@example.com")
            .put("status", "active"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject()
                .put("user_type", "customer")
                .put("status", "active"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Read should succeed");
        assertNotNull(response.getDataArray(), "Should return array");
        assertEquals(2, response.getDataArray().length(), 
            "Should return 2 active customers");
        
        // Verify all records match both filters
        for (int i = 0; i < response.getDataArray().length(); i++) {
            JSONObject record = response.getDataArray().getJSONObject(i);
            assertEquals("customer", record.getString("user_type"));
            assertEquals("active", record.getString("status"));
        }
    }
    
    @Test
    @Order(11)
    @DisplayName("Should return failure when no records match filter")
    void testReadByFilter_NoMatch() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "john_doe")
            .put("user_type", "customer"));
        usersData.put("u2", new JSONObject()
            .put("username", "jane_smith")
            .put("user_type", "admin"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("user_type", "superadmin"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Read should fail when no matches found");
        assertFalse(response.hasData(), "Should not have data");
        assertTrue(response.getMessage().contains("No records found"),
            "Message should indicate no records found");
    }
    
    @Test
    @Order(12)
    @DisplayName("Should include record ID in filtered results")
    void testReadByFilter_IncludesRecordId() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("user123", new JSONObject()
            .put("username", "john_doe")
            .put("user_type", "customer"));
        usersData.put("user456", new JSONObject()
            .put("username", "jane_smith")
            .put("user_type", "customer"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("user_type", "customer"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Read should succeed");
        JSONArray results = response.getDataArray();
        
        for (int i = 0; i < results.length(); i++) {
            JSONObject record = results.getJSONObject(i);
            assertTrue(record.has("id"), "Each record should have an 'id' field");
            String id = record.getString("id");
            assertTrue(id.equals("user123") || id.equals("user456"),
                "ID should be one of the original record IDs");
        }
    }
    
    // ============= Test Cases: Error Handling =============
    
    @Test
    @Order(13)
    @DisplayName("Should return failure for null request")
    void testReadWithNullRequest() {
        // Act
        Response response = db.read(null);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Read should fail for null request");
        assertTrue(response.getMessage().contains("cannot be null"),
            "Error message should mention null request");
    }
    
    @Test
    @Order(14)
    @DisplayName("Should return failure for null table name")
    void testReadWithNullTableName() {
        // Act
        Response response = db.read(new Request(null));
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Read should fail for null table name");
        assertTrue(response.getMessage().contains("required"),
            "Error message should indicate table name is required");
    }
    
    @Test
    @Order(15)
    @DisplayName("Should return failure for empty table name")
    void testReadWithEmptyTableName() {
        // Act
        Response response = db.read(new Request(""));
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Read should fail for empty table name");
        assertTrue(response.getMessage().contains("required"),
            "Error message should indicate table name is required");
    }
    
    @Test
    @Order(16)
    @DisplayName("Should return failure for non-existent table")
    void testReadFromNonExistentTable() {
        // Act
        Response response = db.read(new Request("nonexistent.json"));
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Read should fail for non-existent table");
        assertTrue(response.getMessage().contains("does not exist"),
            "Error message should indicate table doesn't exist");
    }
    
    @Test
    @Order(17)
    @DisplayName("Should return failure for invalid table name not in schema")
    void testReadFromInvalidTable() {
        // Act
        Response response = db.read(new Request("invalid_table.json"));
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertFalse(response.isSuccess(), "Read should fail for invalid table");
        assertTrue(response.getMessage().contains("does not exist in schema"),
            "Error message should mention schema");
    }
    
    // ============= Test Cases: Edge Cases =============
    
    @Test
    @Order(18)
    @DisplayName("Should handle special characters in filter values")
    void testReadByFilterWithSpecialCharacters() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "user@special#123")
            .put("email", "test+tag@example.com"));
        usersData.put("u2", new JSONObject()
            .put("username", "normal_user")
            .put("email", "normal@example.com"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("username", "user@special#123"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Should handle special characters");
        assertEquals(1, response.getDataArray().length());
        assertEquals("user@special#123", 
            response.getDataArray().getJSONObject(0).getString("username"));
    }
    
    @Test
    @Order(19)
    @DisplayName("Should handle numeric values stored as strings in filters")
    void testReadByFilterWithNumericStrings() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "user1")
            .put("age", "25"));
        usersData.put("u2", new JSONObject()
            .put("username", "user2")
            .put("age", "30"));
        usersData.put("u3", new JSONObject()
            .put("username", "user3")
            .put("age", "25"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("age", "25"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Should handle numeric strings");
        assertEquals(2, response.getDataArray().length(), 
            "Should find both records with age=25");
    }
    
    @Test
    @Order(20)
    @DisplayName("Should handle large dataset when reading all records")
    void testReadAllWithLargeDataset() throws IOException {
        // Arrange: Create 100 records
        JSONObject usersData = new JSONObject();
        for (int i = 1; i <= 100; i++) {
            usersData.put("user" + i, new JSONObject()
                .put("username", "user_" + i)
                .put("email", "user" + i + "@example.com")
                .put("user_type", i % 3 == 0 ? "admin" : "customer"));
        }
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName());
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Should handle large dataset");
        assertEquals(100, response.getData().length(), 
            "Should return all 100 records");
    }
    
    @Test
    @Order(21)
    @DisplayName("Should handle whitespace in attribute values")
    void testReadByFilterWithWhitespace() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "  john_doe  ")
            .put("full_name", "John Doe"));
        usersData.put("u2", new JSONObject()
            .put("username", "jane_smith")
            .put("full_name", "Jane Smith"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        // Exact match with whitespace
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("username", "  john_doe  "));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Should match whitespace exactly");
        assertEquals(1, response.getDataArray().length());
    }
    
    @Test
    @Order(22)
    @DisplayName("Should handle filter with non-existent attribute")
    void testReadByFilterWithNonExistentAttribute() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "john_doe")
            .put("email", "john@example.com"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("phone_number", "1234567890"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertFalse(response.isSuccess(), 
            "Should fail when filtering by non-existent attribute");
        assertTrue(response.getMessage().contains("No records found"));
    }
    
    @Test
    @Order(23)
    @DisplayName("Should read from passwords table")
    void testReadFromPasswordsTable() throws IOException {
        // Arrange
        JSONObject passwordsData = new JSONObject();
        passwordsData.put("1", new JSONObject()
            .put("user_id", "user123")
            .put("hash", "hashed_password_123"));
        passwordsData.put("2", new JSONObject()
            .put("user_id", "user456")
            .put("hash", "hashed_password_456"));
        
        writeTableData(Schema.PASSWORDS.tableName(), passwordsData);
        
        Request request = new Request(Schema.PASSWORDS.tableName())
            .keys(new JSONObject().put("user_id", "user123"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Should read from passwords table");
        assertEquals(1, response.getDataArray().length(), "Should find 1 record");
        assertEquals("hashed_password_123", response.getDataArray().getJSONObject(0).getString("hash"));
    }
    
    @Test
    @Order(24)
    @DisplayName("Should read from scrolls table")
    void testReadFromScrollsTable() throws IOException {
        // Arrange
        JSONObject scrollsData = new JSONObject();
        scrollsData.put("scroll1", new JSONObject()
            .put("scroll_name", "Ancient Manuscript")
            .put("upload_date", "2024-01-01")
            .put("download_count", "42"));
        
        writeTableData(Schema.SCROLLS.tableName(), scrollsData);
        
        Request request = new Request(Schema.SCROLLS.tableName());
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Should read from scrolls table");
        assertTrue(response.getData().has("scroll1"));
    }
    
    @Test
    @Order(25)
    @DisplayName("Should handle empty filters object")
    void testReadWithEmptyFilters() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject().put("username", "john"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        // Empty filters JSONObject (length = 0)
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject());
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), 
            "Empty filters should be treated as read all");
        assertEquals(1, response.getData().length());
    }
    
    @Test
    @Order(26)
    @DisplayName("Should handle empty keys object")
    void testReadWithEmptyKeys() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject().put("username", "john"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        // Empty keys JSONObject (length = 0)
        Request request = new Request(Schema.USERS.tableName())
            .keys(new JSONObject());
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess(), 
            "Empty keys should be treated as read all");
        assertEquals(1, response.getData().length());
    }
    
    @Test
    @Order(27)
    @DisplayName("Should handle case-sensitive filter matching")
    void testReadByCaseSensitiveFilter() throws IOException {
        // Arrange
        JSONObject usersData = new JSONObject();
        usersData.put("u1", new JSONObject()
            .put("username", "JohnDoe")
            .put("user_type", "Admin"));
        usersData.put("u2", new JSONObject()
            .put("username", "johndoe")
            .put("user_type", "admin"));
        
        writeTableData(Schema.USERS.tableName(), usersData);
        
        Request request = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("user_type", "Admin"));
        
        // Act
        Response response = db.read(request);
        
        // Assert
        assertTrue(response.isSuccess());
        assertEquals(1, response.getDataArray().length(), 
            "Should only match 'Admin', not 'admin' (case-sensitive)");
        assertEquals("JohnDoe", 
            response.getDataArray().getJSONObject(0).getString("username"));
    }
    
    // ============= Helper Methods =============
    
    /**
     * Creates a Database instance using reflection to access private constructor
     */
    private Database createDatabaseInstance(String dbPath) throws Exception {
        Constructor<Database> constructor = Database.class.getDeclaredConstructor(String.class);
        constructor.setAccessible(true);
        Database instance = constructor.newInstance(dbPath);
        
        // Set this as the singleton instance
        Field instanceField = Database.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, instance);
        
        return instance;
    }
    
    /**
     * Resets the Database singleton instance
     */
    private void resetSingleton() throws Exception {
        Field instance = Database.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);
    }
    
    /**
     * Writes test data to a table file in the test database
     */
    private void writeTableData(String tableName, JSONObject data) throws IOException {
        File tableFile = new File(TEST_DB_PATH, tableName);
        try (FileWriter writer = new FileWriter(tableFile)) {
            writer.write(data.toString());
        }
    }
    
    /**
     * Recursively deletes a directory and its contents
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

