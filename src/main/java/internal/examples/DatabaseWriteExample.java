package internal.examples;

import internal.models.Database;
import internal.models.Schema;
import internal.query.Request;
import internal.query.Response;
import org.json.JSONObject;

import java.time.LocalDate;

/**
 * Demo of database write functionality showing the three user stories
 */
public class DatabaseWriteExample {
    
    public static void main(String[] args) {
        Database db = Database.getInstance();
        
        System.out.println("Database Write Demo");
        System.out.println();
        
        System.out.println("USER STORY 1: Create an account with username and password");
        
        // Step 1a: Create a new user account
        Request createUserRequest = new Request(Schema.USERS.tableName())
            .data(new JSONObject()
                .put("username", "john_doe")
                .put("email", "")
                .put("phone_number", "")
                .put("full_name", "")
                .put("user_type", "customer"));
        
        Response createUserResponse = db.write(createUserRequest);
        System.out.println("1a. Creating user account:");
        System.out.println(createUserResponse.toString());
        System.out.println();
        
        // Get the user ID from the response
        String userId = createUserResponse.getData().getString("id");
        
        // Step 1b: Store password for the user
        Request createPasswordRequest = new Request(Schema.PASSWORDS.tableName())
            .recordId(userId)  // Use same ID as user for easy lookup
            .data(new JSONObject()
                .put("user_id", userId)
                .put("hash", "hashed_password_here"));
        
        Response createPasswordResponse = db.write(createPasswordRequest);
        System.out.println("1b. Storing password:");
        System.out.println(createPasswordResponse.toString());
        System.out.println();
        
        System.out.println("USER STORY 2: Complete profile with email and phone number");
        
        // User now wants to add their email and phone number
        Request updateUserRequest = new Request(Schema.USERS.tableName())
            .recordId(userId)
            .data(new JSONObject()
                .put("email", "john.doe@example.com")
                .put("phone_number", "555-0123")
                .put("full_name", "John Doe"));
        
        Response updateUserResponse = db.modify(updateUserRequest);
        System.out.println("2. Updating user profile:");
        System.out.println(updateUserResponse.toString());
        System.out.println();
        
        System.out.println("USER STORY 3: Upload a scroll with title, author, and date");
        
        // User uploads a scroll
        Request uploadScrollRequest = new Request(Schema.SCROLLS.tableName())
            .data(new JSONObject()
                .put("scroll_name", "Ancient Wisdom")
                .put("user_id", userId)
                .put("upload_date", LocalDate.now().toString())
                .put("binary_path", "uploads/scroll_" + System.currentTimeMillis() + ".pdf")
                .put("download_count", "0"));
        
        Response uploadScrollResponse = db.write(uploadScrollRequest);
        System.out.println("3. Uploading scroll:");
        System.out.println(uploadScrollResponse.toString());
        System.out.println();
        
        System.out.println("VERIFICATION: Reading back all created data");
        
        // Read the user
        Request readUserRequest = new Request(Schema.USERS.tableName())
            .filters(new JSONObject().put("username", "john_doe"));
        Response readUserResponse = db.read(readUserRequest);
        System.out.println("User data:");
        System.out.println(readUserResponse.toString());
        System.out.println();
        
        // Read the scroll
        String scrollId = uploadScrollResponse.getData().getString("id");
        Request readScrollRequest = new Request(Schema.SCROLLS.tableName())
            .filters(new JSONObject().put("user_id", userId));
        Response readScrollResponse = db.read(readScrollRequest);
        System.out.println("Scroll data:");
        System.out.println(readScrollResponse.toString());
        System.out.println();
        
        System.out.println("BONUS: Demonstrate delete functionality");
        
        // Delete the scroll
        Request deleteScrollRequest = new Request(Schema.SCROLLS.tableName())
            .recordId(scrollId);
        Response deleteScrollResponse = db.delete(deleteScrollRequest);
        System.out.println("Deleting scroll:");
        System.out.println(deleteScrollResponse.toString());
        System.out.println();
        
        // Verify deletion
        Request verifyDeleteRequest = new Request(Schema.SCROLLS.tableName());
        Response verifyDeleteResponse = db.read(verifyDeleteRequest);
        System.out.println("Verify scroll deleted (should be empty):");
        System.out.println(verifyDeleteResponse.toString());
        System.out.println();
        
        System.out.println("Demo complete!");
    }
}

