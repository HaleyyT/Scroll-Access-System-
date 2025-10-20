package internal.models.schemas;

/**
 * User model representing a user in the system
 * Schema: {user_id: string primary key, username, email, phone_number, full_name, user_type}
 */
public class User {
    private String userId;
    private String username;
    private String email;
    private String phoneNumber;
    private String fullName;
    private String userType;

    public User(String userId, String username, String email, String phoneNumber, String fullName, String userType) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.fullName = fullName;
        this.userType = userType;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public String getUserType() {
        return userType;
    }

    @Override
    public String toString() {
        return "User{" +
                "userId='" + userId + '\'' +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", phoneNumber='" + phoneNumber + '\'' +
                ", fullName='" + fullName + '\'' +
                ", userType='" + userType + '\'' +
                '}';
    }
}
