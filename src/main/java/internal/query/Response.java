package internal.query;

import org.json.JSONObject;
import org.json.JSONArray;

/**
 * Response Data Object
 * 
 * Represents the result of a database operation (read, write, modify, delete)
 * Contains the status of the operation and the data returned (if applicable)
 */
public class Response {
    private boolean success;
    private String message;
    private JSONObject data;  // For single record
    private JSONArray dataArray;  // For multiple records
    
    public Response(boolean success, String message) {
        this.success = success;
        this.message = message;
        this.data = null;
        this.dataArray = null;
    }
    
    public Response(boolean success, String message, JSONObject data) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.dataArray = null;
    }
    
    public Response(boolean success, String message, JSONArray dataArray) {
        this.success = success;
        this.message = message;
        this.data = null;
        this.dataArray = dataArray;
    }
    
    // Getters
    public boolean isSuccess() {
        return this.success;
    }
    
    public String getMessage() {
        return this.message;
    }
    
    public JSONObject getData() {
        return this.data;
    }
    
    public JSONArray getDataArray() {
        return this.dataArray;
    }
    
    public boolean hasData() {
        return this.data != null || this.dataArray != null;
    }
    
    @Override
    public String toString() {
        JSONObject response = new JSONObject();
        response.put("success", success);
        response.put("message", message);
        if (data != null) {
            response.put("data", data);
        }
        if (dataArray != null) {
            response.put("data", dataArray);
        }
        return response.toString(2);
    }
}
