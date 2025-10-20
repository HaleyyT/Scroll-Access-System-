package internal.query;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * JoinRequest Data Object
 * 
 * Represents a request to perform an inner join between two tables.
 * Supports filtering on the joined table and field selection.
 * 
 * Example usage:
 * <pre>{@code
 * // Get usernames of users who uploaded scrolls with scroll_name="coolScroll"
 * JoinRequest request = new JoinRequest("user.json", "scroll.json")
 *     .on("user_id", "user_id")
 *     .filters(new JSONObject().put("scroll_name", "coolScroll"))
 *     .select(new JSONArray().put("username"));
 * 
 * Response response = db.innerJoin(request);
 * }</pre>
 * 
 * SQL equivalent:
 * SELECT username FROM user INNER JOIN scroll ON user.user_id = scroll.user_id 
 * WHERE scroll_name = 'coolScroll'
 */
public class JoinRequest {
    private String leftTable;       // Main table (e.g., "user.json")
    private String rightTable;      // Table to join with (e.g., "scroll.json")
    private JoinCondition joinCondition;  // How to join the tables
    private JSONObject filters;     // WHERE clause filters (applied to right table)
    private JSONArray selectFields; // Fields to return (optional, null = all fields)

    /**
     * Creates a join request between two tables
     * 
     * @param leftTable The main table name (e.g., "user.json")
     * @param rightTable The table to join with (e.g., "scroll.json")
     */
    public JoinRequest(String leftTable, String rightTable) {
        this.leftTable = leftTable;
        this.rightTable = rightTable;
    }

    /**
     * Specifies the join condition
     * 
     * @param leftField Field name from the left table
     * @param rightField Field name from the right table
     * @return this JoinRequest for method chaining
     */
    public JoinRequest on(String leftField, String rightField) {
        this.joinCondition = new JoinCondition(leftField, rightField);
        return this;
    }

    /**
     * Adds WHERE clause filters (applied to the joined result)
     * 
     * @param filters JSONObject with field-value pairs to filter by
     * @return this JoinRequest for method chaining
     */
    public JoinRequest filters(JSONObject filters) {
        this.filters = filters;
        return this;
    }

    /**
     * Specifies which fields to return in the result
     * 
     * @param selectFields JSONArray of field names to include
     * @return this JoinRequest for method chaining
     */
    public JoinRequest select(JSONArray selectFields) {
        this.selectFields = selectFields;
        return this;
    }

    // Getters
    public String getLeftTable() {
        return leftTable;
    }

    public String getRightTable() {
        return rightTable;
    }

    public JoinCondition getJoinCondition() {
        return joinCondition;
    }

    public JSONObject getFilters() {
        return filters;
    }

    public JSONArray getSelectFields() {
        return selectFields;
    }

    @Override
    public String toString() {
        return String.format("JoinRequest{leftTable='%s', rightTable='%s', on=%s, filters=%s, select=%s}",
            leftTable, rightTable, joinCondition, filters, selectFields);
    }
}

