package auth.repository;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.json.JSONObject;

import internal.models.Database;
import internal.models.Schema;
import internal.query.Request;
import internal.query.Response;

/**
 * Repository for managing password data in password.json
 * Uses the Database API for all operations
 * Hashes passwords using SHA-256
 * "password: {user_id: primary key, hash: str (hash the password and unique user ID)}"
 */
public class PasswordRepository {
    private final Database db;

    public PasswordRepository() {
        this.db = Database.getInstance();
    }

    /**
     * Reads all passwords from the database
     * Returns empty JSONObject if no passwords exist
     */
    private JSONObject readPasswords() {
        Request request = new Request(Schema.PASSWORDS.tableName());
        Response response = db.read(request);
        
        if (response.isSuccess() && response.getData() instanceof JSONObject) {
            return (JSONObject) response.getData();
        }
        return new JSONObject();
    }

    /**
     * Hashes a password with userId using SHA-256
     */
    private String hashPassword(String userId, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String combined = password + userId; // Combine password with userId
            byte[] hash = digest.digest(combined.getBytes());
            
            // Convert byte array to hex string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Saves a password for a user (hashed with userId)
     */
    public void savePassword(String userId, String password) {
        String hashedPassword = hashPassword(userId, password);
        
        JSONObject passwordData = new JSONObject();
        passwordData.put("user_id", userId);
        passwordData.put("hash", hashedPassword);
        
        Request request = new Request(Schema.PASSWORDS.tableName())
            .recordId(userId)
            .data(passwordData);
        
        db.write(request);
    }

    /**
     * Checks if the provided password matches the stored hashed password for the user
     * Returns true if passwords match, false otherwise
     */
    public boolean checkPassword(String userId, String password) {
        JSONObject passwords = readPasswords();
        if (!passwords.has(userId)) {
            return false;
        }
        
        Object passwordEntry = passwords.get(userId);
        String storedHash;
        
        // Handle both old format (direct string) and new format (object with hash field)
        if (passwordEntry instanceof String) {
            storedHash = (String) passwordEntry;
        } else if (passwordEntry instanceof JSONObject) {
            storedHash = ((JSONObject) passwordEntry).getString("hash");
        } else {
            return false;
        }
        
        String inputHash = hashPassword(userId, password);
        return storedHash.equals(inputHash);
    }

    /**
     * Deletes a stored password hash for a user id. Returns true if removed.
     */
    public boolean deletePassword(String userId) {
        Request request = new Request(Schema.PASSWORDS.tableName())
            .recordId(userId);
        
        Response response = db.delete(request);
        return response.isSuccess();
    }
}

