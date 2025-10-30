package auth.repository;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.json.JSONObject;
import org.json.JSONTokener;

import internal.models.Schema;

/**
 * Repository for managing password data in password.json
 * Hashes passwords using SHA-256
 * "password: {user_id: primary key, hash: str (hash the password and unique user ID)}"
 */
public class PasswordRepository {
    private File passwordFile;

    public PasswordRepository() {
        this.passwordFile = new File(Schema.DATABASE.tableName(), Schema.PASSWORDS.tableName());
    }

    /**
     * Reads all passwords from password.json
     * Returns empty JSONObject if file doesn't exist or is empty
     */
    private JSONObject readPasswords() {
        try {
            if (!passwordFile.exists() || passwordFile.length() == 0) {
                return new JSONObject();
            }
            FileReader reader = new FileReader(passwordFile);
            JSONObject passwords = new JSONObject(new JSONTokener(reader));
            reader.close();
            return passwords;
        } catch (IOException | org.json.JSONException e) {
            System.err.println("Error reading passwords: " + e.getMessage());
            return new JSONObject();
        }
    }

    /**
     * Writes all passwords to password.json
     */
    private void writePasswords(JSONObject passwords) {
        try {
            FileWriter writer = new FileWriter(passwordFile);
            // indent of 2
            writer.write(passwords.toString(2));
            writer.close();
        } catch (IOException e) {
            System.err.println("Error writing passwords: " + e.getMessage());
        }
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
        JSONObject passwords = readPasswords();
        String hashedPassword = hashPassword(userId, password);
        passwords.put(userId, hashedPassword);
        writePasswords(passwords);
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
        String storedHash = passwords.getString(userId);
        String inputHash = hashPassword(userId, password);
        return storedHash.equals(inputHash);
    }

    /**
     * Deletes a stored password hash for a user id. Returns true if removed.
     */
    public boolean deletePassword(String userId) {
        JSONObject passwords = readPasswords();
        if (!passwords.has(userId)) return false;
        passwords.remove(userId);
        writePasswords(passwords);
        return true;
    }
}

