package auth.repository;

import internal.models.Database;
import internal.models.Schema;
import internal.models.schemas.User;
import internal.query.Request;
import internal.query.Response;

import org.json.JSONObject;

/**
 * Repository for managing user data in user.json
 * Uses the Database API for all operations
 */
public class UserRepository {
    private final Database db;

    public UserRepository() {
        this.db = Database.getInstance();
    }

    /**
     * Reads all users from the database
     * Returns empty JSONObject if no users exist
     */
    private JSONObject readUsers() {
        Request request = new Request(Schema.USERS.tableName());
        Response response = db.read(request);
        
        if (response.isSuccess() && response.getData() instanceof JSONObject) {
            return (JSONObject) response.getData();
        }
        return new JSONObject();
    }

    /**
     * Finds a user by username
     * Returns null if user doesn't exist
     */
    public User findByUsername(String username) {
        JSONObject users = readUsers();
        for (String userId : users.keySet()) {
            try {
                JSONObject userData = users.getJSONObject(userId);
                String userUsername = userData.optString("username", null);
                if (userUsername != null && userUsername.equals(username)) {
                    return new User(
                        userId,
                        userUsername,
                        userData.optString("email", ""),
                        userData.optString("phone_number", ""),
                        userData.optString("full_name", ""),
                        userData.optString("user_type", "")
                    );
                }
            } catch (Exception e) {
                // Skip malformed user records
                continue;
            }
        }
        return null;
    }

    /**
     * Finds a user by userId
     * Returns null if user doesn't exist
     */
    public User findById(String userId) {
        JSONObject users = readUsers();
        if (users.has(userId)) {
            try {
                JSONObject userData = users.getJSONObject(userId);
                String username = userData.optString("username", null);
                if (username != null) {
                    return new User(
                        userId,
                        username,
                        userData.optString("email", ""),
                        userData.optString("phone_number", ""),
                        userData.optString("full_name", ""),
                        userData.optString("user_type", "")
                    );
                }
            } catch (Exception e) {
                // Return null for malformed user records
                return null;
            }
        }
        return null;
    }

    /**
     * Saves a new user
     * Returns true if successful, false if username or userId already exists
     */
    public boolean saveUser(User user) {
        // Check if username already exists
        if (findByUsername(user.getUsername()) != null) {
            return false;
        }
        
        // Check if userId already exists
        if (findById(user.getUserId()) != null) {
            return false;
        }
        
        // Add new user with all fields
        JSONObject userData = new JSONObject();
        userData.put("username", user.getUsername());
        userData.put("email", user.getEmail());
        userData.put("phone_number", user.getPhoneNumber());
        userData.put("full_name", user.getFullName());
        userData.put("user_type", user.getUserType());
        
        Request request = new Request(Schema.USERS.tableName())
            .recordId(user.getUserId())
            .data(userData);
        
        Response response = db.write(request);
        return response.isSuccess();
    }

    /**
     * Generates a unique user ID
     * Uses simple incremental ID based on current user count
     */
    public String generateUserId() {
        JSONObject users = readUsers();
        int nextId = users.length() + 1;
        
        // Ensure ID is unique (handle edge case of deleted users)
        while (users.has(String.valueOf(nextId))) {
            nextId++;
        }
        
        return String.valueOf(nextId);
    }

    /**
     * Returns all users as a JSONObject (id -> fields)
     */
    public JSONObject listAllUsers() {
        return readUsers();
    }

    /**
     * Deletes a user by id. Returns true if removed.
     */
    public boolean deleteUserById(String userId) {
        Request request = new Request(Schema.USERS.tableName())
            .recordId(userId);
        
        Response response = db.delete(request);
        return response.isSuccess();
    }
}

