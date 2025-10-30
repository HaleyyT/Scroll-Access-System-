package internal.database;

import org.junit.jupiter.api.*;
import internal.models.Database;
import internal.models.Schema;
import internal.query.Request;
import internal.query.Response;
import org.json.JSONObject;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for Database write(), modify(), and delete() methods
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DatabaseWriteTest {
    
    private static final String TEST_DB_PATH = "test-database-write";
    private Database db;
    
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
    
    @AfterEach
    void tearDown() {
        File testDbDir = new File(TEST_DB_PATH);
        if (testDbDir.exists()) {
            deleteDirectory(testDbDir);
        }
    }
    
    @Test
    @Order(1)
    @DisplayName("Should create a new user record with auto-generated ID")
    void testWriteNewUserWithAutoId() {
        // Arrange
        Request request = new Request(Schema.USERS.tableName())
            .data(new JSONObject()
                .put("username", "john_doe")
                .put("email", "john@example.com")
                .put("phone_number", "1234567890")
                .put("full_name", "John Doe")
                .put("user_type", "customer"));
        
        // Act
        Response response = db.write(request);
        
        // Assert
        assertNotNull(response, "Response should not be null");
        assertTrue(response.isSuccess(), "Write should succeed");
        assertNotNull(response.getData(), "Response should contain data");
        
        JSONObject data = response.getData();
        assertTrue(data.has("id"), "Response should include generated ID");
        assertEquals("john_doe", data.getString("username"));
        assertEquals("john@example.com", data.getString("email"));
        
        // Verify data persisted to file
        JSONObject tableData = readTableFile(new File(TEST_DB_PATH, Schema.USERS.tableName()));
        assertTrue(tableData.has(data.getString("id")), "Record should exist in table");
    }
    
    @Test
    @Order(2)
    @DisplayName("Should create a new record with specified ID")
    void testWriteNewRecordWithSpecificId() {
        // Arrange
        Request request = new Request(Schema.SCROLLS.tableName())
            .recordId("scroll123")
            .data(new JSONObject()
                .put("scroll_name", "Ancient Manuscript")
                .put("user_id", "user123")
                .put("upload_date", "2024-01-01")
                .put("binary_path", "/uploads/scroll123.pdf")
                .put("download_count", "0"));
        
        // Act
        Response response = db.write(request);
        
        // Assert
        assertTrue(response.isSuccess(), "Write should succeed");
        assertEquals("scroll123", response.getData().getString("id"));
        
        // Verify data persisted
        JSONObject tableData = readTableFile(new File(TEST_DB_PATH, Schema.SCROLLS.tableName()));
        assertTrue(tableData.has("scroll123"));
        assertEquals("Ancient Manuscript", tableData.getJSONObject("scroll123").getString("scroll_name"));
    }
    
    @Test
    @Order(3)
    @DisplayName("Should fail when writing to non-existent table")
    void testWriteToNonExistentTable() {
        // Arrange
        Request request = new Request("nonexistent.json")
            .data(new JSONObject().put("field", "value"));
        
        // Act
        Response response = db.write(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Write should fail for non-existent table");
        assertTrue(response.getMessage().contains("does not exist in schema"));
    }
    
    @Test
    @Order(4)
    @DisplayName("Should fail when data is null")
    void testWriteWithNullData() {
        // Arrange
        Request request = new Request(Schema.USERS.tableName());
        
        // Act
        Response response = db.write(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Write should fail without data");
        assertTrue(response.getMessage().contains("Data is required"));
    }
    
    @Test
    @Order(5)
    @DisplayName("Should fail when data is empty")
    void testWriteWithEmptyData() {
        // Arrange
        Request request = new Request(Schema.USERS.tableName())
            .data(new JSONObject());
        
        // Act
        Response response = db.write(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Write should fail with empty data");
        assertTrue(response.getMessage().contains("Data is required"));
    }
    
    @Test
    @Order(6)
    @DisplayName("Should update record when ID already exists (upsert behavior)")
    void testWriteDuplicateId() {
        // Arrange - First write
        Request request1 = new Request(Schema.USERS.tableName())
            .recordId("user1")
            .data(new JSONObject().put("username", "john").put("email", ""));
        Response response1 = db.write(request1);
        assertTrue(response1.isSuccess(), "Initial write should succeed");
        
        // Write again with same ID but different data (should update)
        Request request2 = new Request(Schema.USERS.tableName())
            .recordId("user1")
            .data(new JSONObject().put("email", "jane@example.com"));
        
        // Act
        Response response = db.write(request2);
        
        // Assert - Should succeed and update the record
        assertTrue(response.isSuccess(), "Write should succeed and update existing record (upsert)");
        assertEquals("jane@example.com", response.getData().getString("email"));
        assertEquals("john", response.getData().getString("username")); // Original field preserved
        assertTrue(response.getMessage().contains("updated"));
    }
    
    @Test
    @Order(7)
    @DisplayName("Should generate sequential IDs for multiple records")
    void testWriteMultipleRecordsWithAutoId() {
        // Write 3 records
        for (int i = 0; i < 3; i++) {
            Request request = new Request(Schema.USERS.tableName())
                .data(new JSONObject()
                    .put("username", "user" + i)
                    .put("email", "user" + i + "@example.com"));
            
            Response response = db.write(request);
            assertTrue(response.isSuccess());
            assertEquals(String.valueOf(i + 1), response.getData().getString("id"));
        }
        
        // Verify all persisted
        JSONObject tableData = readTableFile(new File(TEST_DB_PATH, Schema.USERS.tableName()));
        assertEquals(3, tableData.length());
    }
    
    
    @Test
    @Order(8)
    @DisplayName("Should modify existing record with partial update")
    void testModifyExistingRecord() {
        // Arrange - Create a user first
        Request createRequest = new Request(Schema.USERS.tableName())
            .data(new JSONObject()
                .put("username", "john_doe")
                .put("email", "")
                .put("phone_number", "")
                .put("full_name", ""));
        Response createResponse = db.write(createRequest);
        String userId = createResponse.getData().getString("id");
        
        // Act - Update email and phone
        Request modifyRequest = new Request(Schema.USERS.tableName())
            .recordId(userId)
            .data(new JSONObject()
                .put("email", "john@example.com")
                .put("phone_number", "555-0123"));
        Response modifyResponse = db.modify(modifyRequest);
        
        // Assert
        assertTrue(modifyResponse.isSuccess(), "Modify should succeed");
        JSONObject updatedData = modifyResponse.getData();
        assertEquals("john@example.com", updatedData.getString("email"));
        assertEquals("555-0123", updatedData.getString("phone_number"));
        assertEquals("john_doe", updatedData.getString("username")); // Original field preserved
        
        // Verify persisted
        JSONObject tableData = readTableFile(new File(TEST_DB_PATH, Schema.USERS.tableName()));
        assertEquals("john@example.com", tableData.getJSONObject(userId).getString("email"));
    }
    
    @Test
    @Order(9)
    @DisplayName("Should create record when modifying non-existent record (upsert behavior)")
    void testModifyNonExistentRecord() {
        // Arrange
        Request request = new Request(Schema.USERS.tableName())
            .recordId("newuser123")
            .data(new JSONObject().put("email", "test@example.com"));
        
        // Act
        Response response = db.modify(request);
        
        // Assert - Should succeed and create the record
        assertTrue(response.isSuccess(), "Modify should succeed and create record if it doesn't exist (upsert)");
        assertEquals("test@example.com", response.getData().getString("email"));
        assertEquals("newuser123", response.getData().getString("id"));
        assertTrue(response.getMessage().contains("created"));
    }
    
    @Test
    @Order(10)
    @DisplayName("Should fail to modify without record ID")
    void testModifyWithoutRecordId() {
        // Arrange
        Request request = new Request(Schema.USERS.tableName())
            .data(new JSONObject().put("email", "test@example.com"));
        
        // Act
        Response response = db.modify(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Modify should fail without record ID");
        assertTrue(response.getMessage().contains("Record ID is required"));
    }
    
    @Test
    @Order(11)
    @DisplayName("Should fail to modify without data")
    void testModifyWithoutData() {
        // Arrange
        Request request = new Request(Schema.USERS.tableName())
            .recordId("1");
        
        // Act
        Response response = db.modify(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Modify should fail without data");
        assertTrue(response.getMessage().contains("Data is required"));
    }
    
    @Test
    @Order(12)
    @DisplayName("Should modify only specified fields, preserving others")
    void testModifyPartialUpdate() {
        // Arrange - Create record with multiple fields
        Request createRequest = new Request(Schema.USERS.tableName())
            .data(new JSONObject()
                .put("username", "alice")
                .put("email", "alice@old.com")
                .put("phone_number", "111-1111")
                .put("full_name", "Alice Wonder")
                .put("user_type", "customer"));
        Response createResponse = db.write(createRequest);
        String userId = createResponse.getData().getString("id");
        
        // Act - Update only email
        Request modifyRequest = new Request(Schema.USERS.tableName())
            .recordId(userId)
            .data(new JSONObject().put("email", "alice@new.com"));
        Response modifyResponse = db.modify(modifyRequest);
        
        // Assert - Only email changed
        JSONObject updatedData = modifyResponse.getData();
        assertEquals("alice@new.com", updatedData.getString("email"));
        assertEquals("111-1111", updatedData.getString("phone_number")); // Preserved
        assertEquals("Alice Wonder", updatedData.getString("full_name")); // Preserved
        assertEquals("customer", updatedData.getString("user_type")); // Preserved
    }
    
    
    @Test
    @Order(13)
    @DisplayName("Should delete existing record")
    void testDeleteExistingRecord() {
        // Arrange - Create a record first
        Request createRequest = new Request(Schema.USERS.tableName())
            .data(new JSONObject().put("username", "temp_user"));
        Response createResponse = db.write(createRequest);
        String userId = createResponse.getData().getString("id");
        
        // Verify it exists
        JSONObject tableBefore = readTableFile(new File(TEST_DB_PATH, Schema.USERS.tableName()));
        assertTrue(tableBefore.has(userId));
        
        // Act - Delete the record
        Request deleteRequest = new Request(Schema.USERS.tableName()).recordId(userId);
        Response deleteResponse = db.delete(deleteRequest);
        
        // Assert
        assertTrue(deleteResponse.isSuccess(), "Delete should succeed");
        assertTrue(deleteResponse.getMessage().contains("deleted successfully"));
        
        // Verify it's gone
        JSONObject tableAfter = readTableFile(new File(TEST_DB_PATH, Schema.USERS.tableName()));
        assertFalse(tableAfter.has(userId), "Record should be deleted");
    }
    
    @Test
    @Order(14)
    @DisplayName("Should fail to delete non-existent record")
    void testDeleteNonExistentRecord() {
        // Arrange
        Request request = new Request(Schema.USERS.tableName()).recordId("nonexistent");
        
        // Act
        Response response = db.delete(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Delete should fail for non-existent record");
        assertTrue(response.getMessage().contains("does not exist"));
    }
    
    @Test
    @Order(15)
    @DisplayName("Should fail to delete without record ID")
    void testDeleteWithoutRecordId() {
        // Arrange
        Request request = new Request(Schema.USERS.tableName());
        
        // Act
        Response response = db.delete(request);
        
        // Assert
        assertFalse(response.isSuccess(), "Delete should fail without record ID");
        assertTrue(response.getMessage().contains("Record ID is required"));
    }
    
    @Test
    @Order(16)
    @DisplayName("Should delete from correct table only")
    void testDeleteFromSpecificTable() {
        // Arrange - Create users and scrolls
        Request userRequest = new Request(Schema.USERS.tableName())
            .recordId("1")
            .data(new JSONObject().put("username", "user1"));
        db.write(userRequest);
        
        Request scrollRequest = new Request(Schema.SCROLLS.tableName())
            .recordId("1")
            .data(new JSONObject().put("scroll_name", "scroll1"));
        db.write(scrollRequest);
        
        // Act - Delete user with ID "1"
        Request deleteRequest = new Request(Schema.USERS.tableName()).recordId("1");
        Response deleteResponse = db.delete(deleteRequest);
        
        // Assert - User deleted, scroll remains
        assertTrue(deleteResponse.isSuccess());
        
        JSONObject userData = readTableFile(new File(TEST_DB_PATH, Schema.USERS.tableName()));
        assertFalse(userData.has("1"), "User should be deleted");
        
        JSONObject scrollData = readTableFile(new File(TEST_DB_PATH, Schema.SCROLLS.tableName()));
        assertTrue(scrollData.has("1"), "Scroll should still exist");
    }
    
    
    @Test
    @Order(17)
    @DisplayName("User Story 1: Create account with username and password")
    void testUserStory1_CreateAccount() {
        // Create user
        Request userRequest = new Request(Schema.USERS.tableName())
            .data(new JSONObject()
                .put("username", "new_user")
                .put("email", "")
                .put("phone_number", "")
                .put("full_name", "")
                .put("user_type", "customer"));
        Response userResponse = db.write(userRequest);
        assertTrue(userResponse.isSuccess());
        String userId = userResponse.getData().getString("id");
        
        // Create password
        Request passwordRequest = new Request(Schema.PASSWORDS.tableName())
            .recordId(userId)
            .data(new JSONObject()
                .put("user_id", userId)
                .put("hash", "hashed_password"));
        Response passwordResponse = db.write(passwordRequest);
        assertTrue(passwordResponse.isSuccess());
        
        // Verify both exist
        JSONObject users = readTableFile(new File(TEST_DB_PATH, Schema.USERS.tableName()));
        JSONObject passwords = readTableFile(new File(TEST_DB_PATH, Schema.PASSWORDS.tableName()));
        assertTrue(users.has(userId));
        assertTrue(passwords.has(userId));
    }
    
    @Test
    @Order(18)
    @DisplayName("User Story 2: Complete profile with email and phone")
    void testUserStory2_CompleteProfile() {
        // Create minimal account
        Request createRequest = new Request(Schema.USERS.tableName())
            .data(new JSONObject()
                .put("username", "incomplete_user")
                .put("email", "")
                .put("phone_number", ""));
        Response createResponse = db.write(createRequest);
        String userId = createResponse.getData().getString("id");
        
        // Complete profile
        Request updateRequest = new Request(Schema.USERS.tableName())
            .recordId(userId)
            .data(new JSONObject()
                .put("email", "complete@example.com")
                .put("phone_number", "555-1234")
                .put("full_name", "Complete User"));
        Response updateResponse = db.modify(updateRequest);
        
        assertTrue(updateResponse.isSuccess());
        assertEquals("complete@example.com", updateResponse.getData().getString("email"));
        assertEquals("555-1234", updateResponse.getData().getString("phone_number"));
    }
    
    @Test
    @Order(19)
    @DisplayName("User Story 3: Upload scroll with title, author, and date")
    void testUserStory3_UploadScroll() {
        // Create user first
        Request userRequest = new Request(Schema.USERS.tableName())
            .data(new JSONObject().put("username", "scroll_uploader"));
        Response userResponse = db.write(userRequest);
        String userId = userResponse.getData().getString("id");
        
        // Upload scroll
        Request scrollRequest = new Request(Schema.SCROLLS.tableName())
            .data(new JSONObject()
                .put("scroll_name", "My Amazing Scroll")
                .put("user_id", userId)
                .put("upload_date", "2024-01-01")
                .put("binary_path", "/uploads/scroll.pdf")
                .put("download_count", "0"));
        Response scrollResponse = db.write(scrollRequest);
        
        assertTrue(scrollResponse.isSuccess());
        assertEquals("My Amazing Scroll", scrollResponse.getData().getString("scroll_name"));
        assertEquals(userId, scrollResponse.getData().getString("user_id"));
        assertEquals("2024-01-01", scrollResponse.getData().getString("upload_date"));
        
        // Verify persisted
        JSONObject scrolls = readTableFile(new File(TEST_DB_PATH, Schema.SCROLLS.tableName()));
        assertTrue(scrolls.length() > 0);
    }
    
    @Test
    @Order(20)
    @DisplayName("Integration: Full CRUD cycle on a user record")
    void testFullCrudCycle() {
        // CREATE
        Request createRequest = new Request(Schema.USERS.tableName())
            .data(new JSONObject()
                .put("username", "crud_user")
                .put("email", "crud@example.com"));
        Response createResponse = db.write(createRequest);
        assertTrue(createResponse.isSuccess());
        String userId = createResponse.getData().getString("id");
        
        // READ
        Request readRequest = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("username", "crud_user"));
        Response readResponse = db.read(readRequest);
        assertTrue(readResponse.isSuccess());
        assertEquals(1, readResponse.getDataArray().length());
        
        // UPDATE
        Request updateRequest = new Request(Schema.USERS.tableName())
            .recordId(userId)
            .data(new JSONObject().put("email", "updated@example.com"));
        Response updateResponse = db.modify(updateRequest);
        assertTrue(updateResponse.isSuccess());
        assertEquals("updated@example.com", updateResponse.getData().getString("email"));
        
        // DELETE
        Request deleteRequest = new Request(Schema.USERS.tableName()).recordId(userId);
        Response deleteResponse = db.delete(deleteRequest);
        assertTrue(deleteResponse.isSuccess());
        
        // Verify deletion
        JSONObject users = readTableFile(new File(TEST_DB_PATH, Schema.USERS.tableName()));
        assertFalse(users.has(userId));
    }
    
    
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
    
    private void resetSingleton() throws Exception {
        Field instance = Database.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);
    }
    
    private JSONObject readTableFile(File tableFile) {
        try {
            if (!tableFile.exists() || tableFile.length() == 0) {
                return new JSONObject();
            }
            FileReader reader = new FileReader(tableFile);
            JSONObject data = new JSONObject(new org.json.JSONTokener(reader));
            reader.close();
            return data;
        } catch (IOException e) {
            return new JSONObject();
        }
    }
    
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

