package internal.query;

/**
 * Represents a join condition between two tables
 * Defines how records from two tables should be matched
 * 
 * Example: JOIN ON user.user_id = scroll.user_id
 * - leftTableField: "user_id" (from left/main table)
 * - rightTableField: "user_id" (from right/join table)
 */
public class JoinCondition {
    private String leftTableField;
    private String rightTableField;

    /**
     * Creates a join condition
     * 
     * @param leftTableField Field name from the left (main) table
     * @param rightTableField Field name from the right (join) table
     */
    public JoinCondition(String leftTableField, String rightTableField) {
        this.leftTableField = leftTableField;
        this.rightTableField = rightTableField;
    }

    public String getLeftTableField() {
        return leftTableField;
    }

    public String getRightTableField() {
        return rightTableField;
    }

    @Override
    public String toString() {
        return leftTableField + " = " + rightTableField;
    }
}

