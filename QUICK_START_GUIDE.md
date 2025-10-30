# Database Write Functionality - Quick Start Guide

## 🚀 Quick Examples

### Create a User (Write)
```java
Database db = Database.getInstance();

Request request = new Request("user.json")
    .data(new JSONObject()
        .put("username", "alice")
        .put("email", "alice@example.com")
        .put("user_type", "customer"));

Response response = db.write(request);
String userId = response.getData().getString("id"); // Auto-generated ID
```

### Update User Profile (Modify)
```java
Request request = new Request("user.json")
    .recordId("1")
    .data(new JSONObject()
        .put("phone_number", "555-1234")
        .put("full_name", "Alice Smith"));

Response response = db.modify(request);
// Only specified fields updated, others preserved
```

### Delete a Record
```java
Request request = new Request("user.json").recordId("1");
Response response = db.delete(request);
```

## 📋 Three User Stories

### 1️⃣ Create Account with Username and Password
```java
// Create user
Request userReq = new Request("user.json")
    .data(new JSONObject().put("username", "john"));
String userId = db.write(userReq).getData().getString("id");

// Store password  
Request pwdReq = new Request("password.json")
    .recordId(userId)
    .data(new JSONObject().put("hash", "hashed_pwd"));
db.write(pwdReq);
```

### 2️⃣ Complete Profile Later
```java
Request req = new Request("user.json")
    .recordId(userId)
    .data(new JSONObject()
        .put("email", "john@example.com")
        .put("phone_number", "555-0123"));
db.modify(req);
```

### 3️⃣ Upload Scroll
```java
Request req = new Request("scroll.json")
    .data(new JSONObject()
        .put("scroll_name", "Ancient Wisdom")
        .put("user_id", userId)
        .put("upload_date", "2024-01-01")
        .put("binary_path", "/uploads/scroll.pdf"));
db.write(req);
```

## ✅ Check Response
```java
Response response = db.write(request);

if (response.isSuccess()) {
    JSONObject data = response.getData();
    // Success!
} else {
    String error = response.getMessage();
    // Handle error
}
```

## 🧪 Run Tests
```bash
# Run write tests
./gradlew test --tests "DatabaseWriteTest"

# Run example
./gradlew runWriteExample

# Run all tests
./gradlew test
```

## 📚 Full Documentation
- **API Reference**: See `DATABASE_WRITE_API.md`
- **Implementation Details**: See `IMPLEMENTATION_SUMMARY.md`
- **Code Examples**: See `src/main/java/internal/examples/DatabaseWriteExample.java`
- **Test Suite**: See `src/test/java/internal/database/DatabaseWriteTest.java`

## 🎯 Key Points
- ✅ Auto-generates IDs if not provided
- ✅ Partial updates with `modify()`
- ✅ Immediate file persistence
- ✅ Detailed error messages
- ✅ Builder pattern for clean API
- ✅ All tests passing

---

**Status**: ✅ Ready to use!

