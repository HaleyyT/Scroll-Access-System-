package auth.model;

/**
 * User model representing a user in the system
 */
public class User {
    private String userId;
    private String username;

    public User(String userId, String username) {
        this.userId = userId;
        this.username = username;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    @Override
    public String toString() {
        return "User{userId='" + userId + "', username='" + username + "'}";
    }
}

