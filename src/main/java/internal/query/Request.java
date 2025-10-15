package internal.query;

import org.json.JSONObject;

/**
 * <h3>Request Data Object</h3>
 * 
 * <p>When making requests to the database, create a Request object and construct with 
 * the desired Request data. It is required to specify a table, but all other fields are optional.</p>
 * 
 * Creating a request object involves building the request with method calls. For example,
 * if you wish to retrieve the user with id "1244", you would build my request like this:
 * 
 * <pre>{@code
 *    Request request = new Request("users").id("u1244")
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
 * // would look like: { 'user_id': 'u1244', 'scroll_id': 's2'}
 * 
 * } </pre>
 * 
 * If you wish to specify rows containing specific attributes, use {@code filter}. Examples,
 * 
 * 
 * 'Retrieve scrolls with the name "illegal-potions"'
 * <pre>{@code
 * Request request = new Request("scroll").filter(
 *      new JSONObject().put("scroll_name", "illegal-potions")
 * )
 * 
 * } </pre>
 * 
 * 
 * Stories & TODO
 * 
 * get the username of User with user_id 123
 * get the username and full_name of User with user_id 123
 * get all the scrolls uploaded by the user 'Rocks D. Xebec' (requires inner join)
 * get all scrolls uploaded between 2025-01-01 and 2025-12-31 (requires mathematical operations and date filtering)
 */

 // Request to see all Users in user (SELECT * FROM USER)
public class Request {
    
    private String table; // required (FROM)
    private String id;
    private JSONObject keys;
    private JSONObject filters; 

    // todo
    private String sortField;
    private String sortOrder;

    public Request(String table) {
        this.table = table;
    }

    // Request setters (building the request)

    /**
     * <p>Set the id of the request to retrieve a specific row. If the table has a composite primary key,
     * id will not retrieve a specific row, but every row satisfying the provided id.</p>
     * 
     * <br><b>Usage</b></br>
     * <p>Retrieve the user with id "u1244"</p>
     * <pre>{@code
     * Request request = new Request("user").id("u1244")
     * }</pre>
     * 
     * 
     * 
     * @param id the id of the row to retrieve
     * @return the updated request object
     */
    public Request id(String id) {
        this.id = id;
        return this;
    }

    /**
     * <p>Set the keys of the request to retrieve a specific row in a table with a composite primary key. You must specify the 
     * identifying fields in the JSONObjects passed into this method.</p>
     * 
     * <br><b>Usage</b></br>
     * <p>Retrieve the user with id "u1244" and scroll id "s2"</p>
     * <pre>{@code
     * Request request = new Request("user_scroll").keys(new JSONObject().put("user_id", "u1244").put("scroll_id", "s2"))
     * }</pre>
     * 
     * @param keys : JSONObject containing the keys of the row to retrieve
     * @return the updated request object
     */
    public Request keys(JSONObject keys) { 
        this.keys = keys; 
        return this;
    }

    /**
     * <p>Set the filters of the request to retrieve rows satisfying the provided filters. Functionally simil</p>
     * 
     * <br><b>Usage</b></br>
     * <p>Retrieve the scrolls with the name "illegal-potions"</p>
     * <pre>{@code
     * Request request = new Request("scroll").filters(new JSONObject().put("scroll_name", "illegal-potions"))
     * }</pre>
     * 
     * @param filters : JSONObject containing the filters of the row to retrieve
     * @return The updated request object
     */
    public Request filters(JSONObject filters) {
        this.filters = filters;
        return this;
    }

    // Request getters (to be used by database backend)
    public String getTable() {
        return this.table;
    }

    public String getId() {
        return this.id;
    }

    public JSONObject getKeys() {
        return this.keys;
    }

    public JSONObject getFilters() {
        return this.filters;
    }
}
