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

    public String getSortField() {
        return this.sortField;
    }

    public String getSortOrder() {
        return this.sortOrder;
    }
}
