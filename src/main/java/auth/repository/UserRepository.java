package auth.repository;

import internal.models.Schema;
import internal.models.schemas.User;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * Repository for managing user data in user.json
 * Handles reading and writing user records
 */
public class UserRepository {
    private File userFile;

    public UserRepository() {
        this.userFile = new File(Schema.DATABASE.tableName(), Schema.USERS.tableName());
    }

    /**
     * Reads all users from user.json
     * Returns empty JSONObject if file doesn't exist or is empty
     */
    private JSONObject readUsers() {
        try {
            if (!userFile.exists() || userFile.length() == 0) {
                return new JSONObject();
            }
            FileReader reader = new FileReader(userFile);
            JSONObject users = new JSONObject(new JSONTokener(reader));
            reader.close();
            return users;
        } catch (IOException | org.json.JSONException e) {
            System.err.println("Error reading users: " + e.getMessage());
            return new JSONObject();
        }
    }

    /**
     * Writes all users to user.json
     */
    private void writeUsers(JSONObject users) {
        try {
            FileWriter writer = new FileWriter(userFile);
            //indent of 2
            writer.write(users.toString(2));
            writer.close();
        } catch (IOException e) {
            System.err.println("Error writing users: " + e.getMessage());
        }
    }

    /**
     * Finds a user by username
     * Returns null if user doesn't exist
     */
    public User findByUsername(String username) {
        JSONObject users = readUsers();
        for (String userId : users.keySet()) {
            JSONObject userData = users.getJSONObject(userId);
            if (userData.getString("username").equals(username)) {
                return new User(
                    userId,
                    userData.getString("username"),
                    userData.optString("email", ""),
                    userData.optString("phone_number", ""),
                    userData.optString("full_name", ""),
                    userData.optString("user_type", "")
                );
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
            JSONObject userData = users.getJSONObject(userId);
            return new User(
                userId,
                userData.getString("username"),
                userData.optString("email", ""),
                userData.optString("phone_number", ""),
                userData.optString("full_name", ""),
                userData.optString("user_type", "")
            );
        }
        return null;
    }

    /**
     * Saves a new user
     * Returns true if successful, false if username or userId already exists
     */
    public boolean saveUser(User user) {
        JSONObject users = readUsers();
        
        // Check if username already exists
        if (findByUsername(user.getUsername()) != null) {
            return false;
        }
        
        // Check if userId already exists (ensure unique user_id)
        if (users.has(user.getUserId())) {
            return false;
        }
        
        // Add new user with all fields
        JSONObject userData = new JSONObject();
        userData.put("username", user.getUsername());
        userData.put("email", user.getEmail());
        userData.put("phone_number", user.getPhoneNumber());
        userData.put("full_name", user.getFullName());
        userData.put("user_type", user.getUserType());
        users.put(user.getUserId(), userData);
        
        writeUsers(users);
        return true;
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
        JSONObject users = readUsers();
        if (!users.has(userId)) return false;
        users.remove(userId);
        writeUsers(users);
        return true;
    }
}

