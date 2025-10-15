package internal.database;

public enum Schema {
    DATABASE ("database"),
    USERS ("user.json"),
    SCROLLS ("scroll.json"),
    PASSWORDS("password.json");
    
    private final String tableName;

    Schema(String tableName) {
        this.tableName = tableName;
    }

    public String tableName() {
        return this.tableName;
    }
    
    public String fileNameWithoutExtension() {
        return this.tableName.replace(".json", "");
    }
}
