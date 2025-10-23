# Database Write API Documentation

## Overview

The Database class now provides comprehensive CRUD (Create, Read, Update, Delete) operations following the same design pattern as the existing read functionality. Users can create Request objects and call database methods to interact with the data.

## Table of Contents

- [Write Operations (INSERT)](#write-operations-insert)
- [Modify Operations (UPDATE)](#modify-operations-update)
- [Delete Operations (DELETE)](#delete-operations-delete)
- [User Story Examples](#user-story-examples)
- [Error Handling](#error-handling)

---

## Write Operations (INSERT)

### Purpose
Creates new records in the database with automatic ID generation or custom IDs.

### Method Signature
```java
public Response write(Request request)
```

### Request Parameters
- **table** (required): Name of the table (e.g., "user.json", "scroll.json", "password.json")
- **data** (required): JSONObject containing the record attributes
- **recordId** (optional): Custom ID for the record. If not provided, an ID will be auto-generated

### Examples

#### Example 1: Create a user with auto-generated ID
```java
Database db = Database.getInstance();

Request request = new Request(Schema.USERS.tableName())
    .data(new JSONObject()
        .put("username", "john_doe")
        .put("email", "john@example.com")
        .put("phone_number", "1234567890")
        .put("full_name", "John Doe")
        .put("user_type", "customer"));

Response response = db.write(request);

if (response.isSuccess()) {
    String userId = response.getData().getString("id");
    System.out.println("User created with ID: " + userId);
}
```

#### Example 2: Create a scroll with specific ID
```java
Request request = new Request(Schema.SCROLLS.tableName())
    .recordId("scroll123")
    .data(new JSONObject()
        .put("scroll_name", "Ancient Manuscript")
        .put("user_id", "user123")
        .put("upload_date", "2024-01-01")
        .put("binary_path", "/uploads/scroll123.pdf")
        .put("download_count", "0"));

Response response = db.write(request);
```

#### Example 3: Create a password entry
```java
Request request = new Request(Schema.PASSWORDS.tableName())
    .recordId(userId)  // Use user ID for easy lookup
    .data(new JSONObject()
        .put("user_id", userId)
        .put("hash", "hashed_password_value"));

Response response = db.write(request);
```

### Response
- **success**: `true` if write succeeded, `false` otherwise
- **message**: Description of the result
- **data**: JSONObject containing the created record (including the generated/provided ID)

### Error Cases
- Request is null
- Table name is missing or invalid
- Data is null or empty
- Record ID already exists (use `modify()` instead)
- Table does not exist in schema

---

## Modify Operations (UPDATE)

### Purpose
Updates existing records in the database. Supports partial updates (only specified fields are modified).

### Method Signature
```java
public Response modify(Request request)
```

### Request Parameters
- **table** (required): Name of the table
- **recordId** (required): ID of the record to modify
- **data** (required): JSONObject containing the fields to update

### Examples

#### Example 1: Update user email and phone number
```java
Request request = new Request(Schema.USERS.tableName())
    .recordId("1")
    .data(new JSONObject()
        .put("email", "newemail@example.com")
        .put("phone_number", "9876543210"));

Response response = db.modify(request);

// Original fields (username, full_name, user_type) are preserved
```

#### Example 2: Update scroll download count
```java
Request request = new Request(Schema.SCROLLS.tableName())
    .recordId("scroll123")
    .data(new JSONObject()
        .put("download_count", "100"));

Response response = db.modify(request);
```

#### Example 3: Complete user profile (partial update)
```java
// User initially created with minimal info
Request updateRequest = new Request(Schema.USERS.tableName())
    .recordId(userId)
    .data(new JSONObject()
        .put("email", "john.doe@example.com")
        .put("phone_number", "555-0123")
        .put("full_name", "John Doe"));

Response response = db.modify(updateRequest);
```

### Response
- **success**: `true` if modification succeeded, `false` otherwise
- **message**: Description of the result
- **data**: JSONObject containing the complete updated record (including ID)

### Error Cases
- Request is null
- Table name is missing or invalid
- Record ID is missing
- Data is null or empty
- Record does not exist
- Table does not exist in schema

---

## Delete Operations (DELETE)

### Purpose
Removes records from the database.

### Method Signature
```java
public Response delete(Request request)
```

### Request Parameters
- **table** (required): Name of the table
- **recordId** (required): ID of the record to delete

### Examples

#### Example 1: Delete a user
```java
Request request = new Request(Schema.USERS.tableName())
    .recordId("1");

Response response = db.delete(request);
```

#### Example 2: Delete a scroll
```java
Request request = new Request(Schema.SCROLLS.tableName())
    .recordId("scroll123");

Response response = db.delete(request);
```

### Response
- **success**: `true` if deletion succeeded, `false` otherwise
- **message**: Description of the result

### Error Cases
- Request is null
- Table name is missing or invalid
- Record ID is missing
- Record does not exist
- Table does not exist in schema

---

## User Story Examples

### User Story 1: Create an account with username and password

**Scenario**: A new user wants to create an account with just a username and password.

```java
Database db = Database.getInstance();

// Step 1: Create user account
Request userRequest = new Request(Schema.USERS.tableName())
    .data(new JSONObject()
        .put("username", "new_user")
        .put("email", "")
        .put("phone_number", "")
        .put("full_name", "")
        .put("user_type", "customer"));

Response userResponse = db.write(userRequest);
String userId = userResponse.getData().getString("id");

// Step 2: Store password
Request passwordRequest = new Request(Schema.PASSWORDS.tableName())
    .recordId(userId)
    .data(new JSONObject()
        .put("user_id", userId)
        .put("hash", hashPassword("user_password")));

Response passwordResponse = db.write(passwordRequest);

if (userResponse.isSuccess() && passwordResponse.isSuccess()) {
    System.out.println("Account created successfully!");
}
```

### User Story 2: Complete profile with email and phone number

**Scenario**: An existing user wants to add their email and phone number to their profile.

```java
// User already exists with userId = "1"
Request updateRequest = new Request(Schema.USERS.tableName())
    .recordId("1")
    .data(new JSONObject()
        .put("email", "user@example.com")
        .put("phone_number", "555-1234")
        .put("full_name", "Full Name"));

Response response = db.modify(updateRequest);

if (response.isSuccess()) {
    System.out.println("Profile updated successfully!");
}
```

### User Story 3: Upload a scroll with title, author, and date

**Scenario**: A user wants to upload a scroll with metadata showing who uploaded it and when.

```java
// Assuming userId is already known
String userId = "1";
String scrollPath = "/uploads/scroll_" + System.currentTimeMillis() + ".pdf";

Request uploadRequest = new Request(Schema.SCROLLS.tableName())
    .data(new JSONObject()
        .put("scroll_name", "Ancient Wisdom")
        .put("user_id", userId)
        .put("upload_date", LocalDate.now().toString())
        .put("binary_path", scrollPath)
        .put("download_count", "0"));

Response response = db.write(uploadRequest);

if (response.isSuccess()) {
    String scrollId = response.getData().getString("id");
    System.out.println("Scroll uploaded with ID: " + scrollId);
}
```

---

## Error Handling

All database operations return a `Response` object with detailed error information.

### Checking for Success
```java
Response response = db.write(request);

if (response.isSuccess()) {
    // Operation succeeded
    JSONObject data = response.getData();
    // Process data
} else {
    // Operation failed
    String errorMessage = response.getMessage();
    System.err.println("Error: " + errorMessage);
}
```

### Common Error Messages

| Error | Cause | Solution |
|-------|-------|----------|
| "Request cannot be null" | Request object is null | Create a valid Request object |
| "Table name is required" | Table name is missing/empty | Specify a valid table name |
| "Data is required for write operation" | No data provided | Add data using `.data()` |
| "Record ID is required for modify operation" | No record ID for modify | Specify record ID using `.recordId()` |
| "Record with ID 'X' already exists" | Duplicate ID on write | Use `modify()` instead or choose different ID |
| "Record with ID 'X' does not exist" | Record not found | Verify the record exists before modifying/deleting |
| "Table 'X' does not exist in schema" | Invalid table name | Use Schema enum constants |

---

## Schema Constants

Use the Schema enum for type-safe table names:

```java
Schema.USERS.tableName()      // "user.json"
Schema.SCROLLS.tableName()    // "scroll.json"
Schema.PASSWORDS.tableName()  // "password.json"
```

---

## Database File Structure

Records are stored as JSON objects in files:

```json
{
  "1": {
    "username": "john_doe",
    "email": "john@example.com",
    "phone_number": "1234567890",
    "full_name": "John Doe",
    "user_type": "customer"
  },
  "2": {
    "username": "jane_smith",
    "email": "jane@example.com",
    "phone_number": "9876543210",
    "full_name": "Jane Smith",
    "user_type": "admin"
  }
}
```

---

## Testing

Comprehensive tests are available in:
- `src/test/java/internal/database/DatabaseWriteTest.java` - Unit and integration tests
- `src/main/java/internal/examples/DatabaseWriteExample.java` - Usage examples

Run tests:
```bash
./gradlew test --tests "internal.database.DatabaseWriteTest"
```

Run example:
```bash
./gradlew runWriteExample
```

---

## Implementation Details

### Auto-Generated IDs
- IDs are generated as sequential integers starting from 1
- If records are deleted, the system ensures uniqueness by checking existing IDs
- IDs are stored as strings for consistency

### Data Persistence
- All operations immediately persist to disk
- Files are formatted with 2-space indentation for readability
- Atomic file writes ensure data integrity

### Thread Safety
- Current implementation uses a singleton pattern
- Consider adding synchronization for concurrent access if needed

---

## Summary

The Database write API provides a clean, consistent interface for data manipulation:

1. **Write**: Create new records with `db.write(request)`
2. **Modify**: Update existing records with `db.modify(request)`
3. **Delete**: Remove records with `db.delete(request)`
4. **Read**: Query records with `db.read(request)` (existing functionality)

All operations follow the Request/Response pattern, providing detailed success/failure information and supporting method chaining for building requests.

