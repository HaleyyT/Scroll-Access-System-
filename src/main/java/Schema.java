public enum Schema {
    DATABASE ("database"),
    USERS ("users.json"),
    SCROLLS ("scrolls.json"),
    PASSWORDS("passwords.json");
    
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
