package internal.query;

import org.json.JSONObject;

/**
 * Request Data Object
 * 
 * When making requests to the database, create a Request object and construct with 
 * the desired Request data. It is required to specify a table, but all other fields are optional.
 * 
 * Creating a request object involves building the request with method calls. For example,
 * if you wish to retrieve the user with id "1244", you would build my request like this:
 * 
 * <pre>{@code
 *    Request request = new Request("users").keys(
 *    new JSONObject().put("user_id", "u1244")
 * )
 * }</pre>
 * 
 * If you are requesting a table with a composite primary key and wish to retrieve a specific
 * row,
 * 
 * <pre>{@code
 * Request request = new Request("user_scroll").keys(
 *    new JSONObject().put("user_id", "u1244").put("scroll_id", "s2")
 * ) 
 * // { 'user_id': 'u1244', 'scroll_id': 's2'}
 * 
 * } </pre>
 * 
 * Stories
 * get the username of User with user_id 123
 * get the username and full_name of User with user_id 123
 * filter(new JSONObject().put("column", ))
 * 
 * 
 */

// Request to see all Users in user (SELECT * FROM USER)
public class Request {
    
    private String table; // required (FROM)
    private JSONObject keys;
    private JSONObject filters; // required
    private JSONObject data; // for write/modify operations
    private String recordId; // for specifying which record to modify/delete

    // todo
    private String sortField;
    private String sortOrder;

    public Request(String table) {
        this.table = table;
    }

    public Request keys(JSONObject keys) { 
        this.keys = keys; 
        return this;
    }

    public Request filters(JSONObject filters) {
        this.filters = filters;
        return this;
    }

    /**
     * Provide the payload for data-changing operations.
     * 
     * <p>Usage:</p>
     * <ul>
     *   <li><b>Write (INSERT):</b> all attributes for the new record</li>
     *   <li><b>Modify (UPDATE):</b> only the fields to update (partial update)</li>
     * </ul>
     * 
     * <p>Examples:</p>
     * <pre>{@code
     * // Create a user (auto-generated ID)
     * Request r = new Request("user.json")
     *     .data(new JSONObject()
     *         .put("username", "john_doe")
     *         .put("email", "john@example.com"));
     * 
     * // Update a user (recordId is required for modify)
     * Request r = new Request("user.json")
     *     .recordId("1")
     *     .data(new JSONObject()
     *         .put("email", "new@example.com"));
     * }</pre>
     * 
     * @param data JSON object representing the record fields to write or update
     * @return this Request (for chaining)
     */
    public Request data(JSONObject data) {
        this.data = data;
        return this;
    }

    /**
     * Set the identifier of the record to target.
     * 
     * <p>Usage:</p>
     * <ul>
     *   <li><b>Modify (UPDATE):</b> required to select which record to change</li>
     *   <li><b>Delete (DELETE):</b> required to select which record to remove</li>
     *   <li><b>Write (INSERT):</b> optional — provide to force a specific ID, 
     *       otherwise the database will generate one</li>
     * </ul>
     * 
     * <p>Examples:</p>
     * <pre>{@code
     * // Persist a password with a specific ID (matches the user ID)
     * Request r = new Request("password.json")
     *     .recordId(userId)
     *     .data(new JSONObject()
     *         .put("user_id", userId)
     *         .put("hash", "..."));
     * 
     * // Delete a user
     * Request r = new Request("user.json")
     *     .recordId("1");
     * }</pre>
     * 
     * @param recordId the ID of the record affected by modify/delete, or the ID to use for write
     * @return this Request (for chaining)
     */
    public Request recordId(String recordId) {
        this.recordId = recordId;
        return this;
    }

    // Getters
    public String getTable() {
        return this.table;
    }

    public JSONObject getKeys() {
        return this.keys;
    }

    public JSONObject getFilters() {
        return this.filters;
    }

    public JSONObject getData() {
        return this.data;
    }

    public String getRecordId() {
        return this.recordId;
    }

    public String getSortField() {
        return this.sortField;
    }

    public String getSortOrder() {
        return this.sortOrder;
    }
}
