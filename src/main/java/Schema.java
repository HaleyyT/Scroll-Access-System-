public enum Schema {
    DATABASE ("database"),
    USER_ACCOUNT ("user_account"),
    ACCOUNT_PASSWORD ("account_password"),
    ACCOUNT_UPLOAD ("account_upload");
    
    private final String tableName;

    Schema(String tableName) {
        this.tableName = tableName;
    }

    public String tableName() {
        return this.tableName;
    }
}
