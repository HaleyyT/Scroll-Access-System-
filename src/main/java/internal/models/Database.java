package internal.models;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import internal.api.DatabaseRequests;
import internal.query.Request;
import internal.query.Response;

/* PROPOSED DATABASE SCHEMA (increment 1)
 * user: {user_id: string primary key, username, email, phone_number, full_name, user_type} - let user_id = -1 for guest user
 * password: {user_id: primary key, hash: str (hash the password and unique user ID)}
 * user_scroll (relationship): composite key (user_id, scroll_id) {user_id: primary key, scroll_id: distinct (uphold one to many relationship)}
 * scroll: {scroll_id: string primary key, scroll_name, binary_path, upload_date, download_count, upload_count?}
 */

public class Database implements DatabaseRequests {
    // private int table_count; // decide: know at compile time?
    public final String UPLOADS = "uploads";

    private static Database instance;
    private JSONObject dbFilesystem; 

    private Database() {
        // initialisation code

        this.dbFilesystem = new JSONObject();
        // iteration 1 implementation: hardcode root db as "./database/"
        initDB(dbFilesystem, Schema.DATABASE.tableName());
    }

    /**
    * Initialises a database in the users filesystem at the specified path if it doesn't already exist,
    * else loads the database into memory
    *
    * Throws error if directory creation failed, or there was a failure when trying to load pre-existing directory
    */
    private File initDB(JSONObject dbFilesystem, String path) {
        
        File root = new File(path);
        
        // Check if path exists and is a directory (load existing DB)
        if (root.exists() && root.isDirectory()) {
            loadDB(root);
        } 
        // Check if path exists but is a file (error case)
        else if (root.exists() && !root.isDirectory()) {
            throw new Error("Failed to create a directory: " + path + "\nDo you have write permissions?");
        } 
        // Path doesn't exist, create new DB
        else {
            if (root.mkdir()) {
                createDB(root);
                System.out.printf("Successfully created db at %s\n", path);
            } else {
                throw new Error("Failed to create a directory: " + path + "\nDo you have write permissions?");
            }
        }
        return root;
    }



    /**
     * Load existing database into memory. Expects a standardised relational DB schema
     * 
     * Handles files gracefully by logging a warning and continuing
     * 
     */
    private void loadDB(File path) {
        // TODO: handle broken database
        File[] schemaContents = path.listFiles();
        
        JSONArray schemaArray = new JSONArray();

        // for each file in the root of the database
        for (File table: schemaContents) {
            // get the path of the file
            // String pth = table.getPath();
            String fname = table.getName();
            String pth = table.getPath();


            if (table.isFile()) {
                Schema schemaValue = getSchemaFromFName(fname);

                if (schemaValue != null) {
                    switch(schemaValue) {
                        case USERS -> {
                            System.out.println("found users!");
                            schemaArray.put(pth.toString());
                        }
                        case SCROLLS -> {
                            System.out.println("Found scrolls");
                            schemaArray.put(pth.toString());
                        }
                        case PASSWORDS -> {
                            System.out.println("Found passwords");
                            schemaArray.put(pth.toString());
                        }
                        default -> {
                        }
                    }
                    // Should never reach here if getSchemaFromFName works correctly
                } else {
                    System.out.println("Found a file not in Schema enum... What is '" + pth + "'?");
                }
            } else if (table.getName().equals(UPLOADS)) {
                // Handle uploads directory - currently just ignoring it
                System.out.println("Found uploads directory");
            } else {
                // Yet to implement how to handle directories. Delete?
                System.out.println("Warning: Found unexpected directory in database: " + pth + ". Ignoring.");
            }
        }
        this.dbFilesystem.put("root", path.getPath());
        this.dbFilesystem.put(path.toString(), schemaArray);
        
    }
    private void createDB(File root) {
        System.out.println("dutty!");

        // create the schema
        JSONArray schemaArray = new JSONArray();
        for (int i = 0; i < Schema.values().length; i++) {
            Schema table = Schema.values()[i];
            if (table == Schema.DATABASE) continue;

            schemaArray.put(table.tableName());
        }
        this.dbFilesystem.put(root.toString(), schemaArray);
        this.dbFilesystem.put(UPLOADS, UPLOADS);

        // create the filestructure
        try {
            for (int i = 0; i < Schema.values().length; i++) {
                Schema table = Schema.values()[i];
                if (table == Schema.DATABASE) continue;
                
                File tableFile = new File(root, table.tableName());
                if (tableFile.createNewFile()) {
                    // Initialize the file with an empty JSON object
                    try (FileWriter writer = new FileWriter(tableFile)) {
                        writer.write("{}");
                    }
                    System.out.println("Created table file: " + table.tableName());
                }
            }
            
            // Create uploads directory
            File uploadsDir = new File(root, UPLOADS);
            if (uploadsDir.mkdir()) {
                System.out.println("Created uploads directory");
            }
        } catch (IOException e) {
            throw new Error("Failed to create database file structure: " + e.getMessage());
        }
    }

    // TODO: add saveDB method?
    
    /**
     * Looks in the schema enum for a match with directories in the physical db.
     * Returns null if the filename provided by `pth` is not a table in the schema
     */
    private Schema getSchemaFromFName(String pth) {
        for (Schema schema : Schema.values()) {
            if (schema.tableName().equals(pth)) {
                return schema;
            }
        }
        return null; // or throw exception if path not found
    }
    
    public JSONObject getDB() {
        return this.dbFilesystem;
    }

    public static Database getInstance() {
        if (instance == null) {
            instance = new Database();
        }
        return instance;
    }

    /**
     * Reads data from the database based on the provided Request
     * 
     * <p>Supports three types of queries:</p>
     * <ul>
     *   <li><b>Read by Primary Key(s):</b> Retrieve specific record(s) using primary key(s)</li>
     *   <li><b>Read by Filters:</b> Retrieve records matching specific attribute values</li>
     *   <li><b>Read All:</b> Retrieve all records from a table (SELECT * equivalent)</li>
     * </ul>
     * 
     * <h4>Examples:</h4>
     * 
     * <pre>{@code
     * // Example 1: Read all users
     * Request request = new Request("user.json");
     * Response response = db.read(request);
     * 
     * // Example 2: Read user by primary key
     * Request request = new Request("user.json").keys(
     *     new JSONObject().put("user_id", "123")
     * );
     * Response response = db.read(request);
     * 
     * // Example 3: Read users by filter
     * Request request = new Request("user.json").filters(
     *     new JSONObject().put("username", "john").put("user_type", "admin")
     * );
     * Response response = db.read(request);
     * }</pre>
     * 
     * @param request The Request object containing table name and optional query parameters
     * @return Response object containing success status, message, and data (if found)
     */
    @Override
    public Response read(Request request) {
        if (request == null) {
            return new Response(false, "Request cannot be null");
        }
        
        String tableName = request.getTable();
        if (tableName == null || tableName.isEmpty()) {
            return new Response(false, "Table name is required");
        }
        
        // Validate table exists in schema
        Schema schema = getSchemaFromFName(tableName);
        if (schema == null) {
            return new Response(false, "Table '" + tableName + "' does not exist in schema");
        }
        
        // Read the table file
        File tableFile = new File(Schema.DATABASE.tableName(), schema.tableName());
        JSONObject tableData = readTableFile(tableFile);
        
        if (tableData == null) {
            return new Response(false, "Error reading table file: " + schema.tableName());
        }
        
        // Handle different query types
        JSONObject keys = request.getKeys();
        JSONObject filters = request.getFilters();
        
        // Case 1: Query by primary key(s)
        if (keys != null && keys.length() > 0) {
            return readByKeys(tableData, keys);
        }
        
        // Case 2: Query by filters (attributes)
        if (filters != null && filters.length() > 0) {
            return readByFilters(tableData, filters);
        }
        
        // Case 3: Return all records (SELECT * FROM table)
        return new Response(true, "Retrieved all records from " + tableName, tableData);
    }
    
    /**
     * Reads a table file and returns its contents as a JSONObject
     * Returns null if there's an error reading the file
     */
    private JSONObject readTableFile(File tableFile) {
        try {
            if (!tableFile.exists() || tableFile.length() == 0) {
                return new JSONObject();
            }
            FileReader reader = new FileReader(tableFile);
            JSONObject data = new JSONObject(new JSONTokener(reader));
            reader.close();
            return data;
        } catch (IOException | org.json.JSONException e) {
            System.err.println("Error reading table file: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Reads records by primary key(s)
     * For simple keys: {"user_id": "123"}
     * For composite keys: {"user_id": "123", "scroll_id": "456"}
     */
    private Response readByKeys(JSONObject tableData, JSONObject keys) {
        // For single primary key (most common case)
        if (keys.length() == 1) {
            String keyName = keys.keys().next();
            String keyValue = keys.getString(keyName);
            
            if (tableData.has(keyValue)) {
                JSONObject record = tableData.getJSONObject(keyValue);
                // Add the primary key to the record for completeness
                record.put(keyName, keyValue);
                return new Response(true, "Record found", record);
            } else {
                return new Response(false, "No record found with " + keyName + " = " + keyValue);
            }
        }
        
        // For composite primary keys
        // In this case, we need to match all key fields
        JSONArray matchingRecords = new JSONArray();
        for (String recordId : tableData.keySet()) {
            JSONObject record = tableData.getJSONObject(recordId);
            boolean matches = true;
            
            for (String keyName : keys.keySet()) {
                String expectedValue = keys.getString(keyName);
                String actualValue = record.optString(keyName, "");
                
                if (!expectedValue.equals(actualValue)) {
                    matches = false;
                    break;
                }
            }
            
            if (matches) {
                matchingRecords.put(record);
            }
        }
        
        if (matchingRecords.length() > 0) {
            return new Response(true, "Found " + matchingRecords.length() + " matching record(s)", matchingRecords);
        } else {
            return new Response(false, "No records found matching the provided keys");
        }
    }
    
    /**
     * Reads records by filters (attribute matching)
     * Example: {"username": "john", "user_type": "admin"}
     * Returns all records where ALL filter conditions match
     */
    private Response readByFilters(JSONObject tableData, JSONObject filters) {
        JSONArray matchingRecords = new JSONArray();
        
        for (String recordId : tableData.keySet()) {
            JSONObject record = tableData.getJSONObject(recordId);
            boolean matches = true;
            
            // Check if all filter conditions match
            for (String filterKey : filters.keySet()) {
                String expectedValue = filters.getString(filterKey);
                String actualValue = record.optString(filterKey, "");
                
                if (!expectedValue.equals(actualValue)) {
                    matches = false;
                    break;
                }
            }
            
            if (matches) {
                // Add the record ID to the record for completeness
                JSONObject recordCopy = new JSONObject(record.toString());
                recordCopy.put("id", recordId);
                matchingRecords.put(recordCopy);
            }
        }
        
        if (matchingRecords.length() > 0) {
            return new Response(true, "Found " + matchingRecords.length() + " matching record(s)", matchingRecords);
        } else {
            return new Response(false, "No records found matching the provided filters");
        }
    }

    @Override
    public Response write(Request request) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'write'");
    }

    @Override
    public Response modify(Request request) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'modify'");
    }

    @Override
    public Response delete(Request request) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'delete'");
    }
    
    /**
     * Returns a JSON-like string representation of the database schema structure
     * (not the actual data contents)
     */
    @Override
    public String toString() {
        JSONObject schemaView = new JSONObject();
        
        // Add tables to schema view
        JSONArray tables = new JSONArray();
        for (Schema schema : Schema.values()) {
            if (schema == Schema.DATABASE) continue;
            tables.put(schema.tableName());
        }
        schemaView.put("tables", tables);
        
        // Add uploads directory
        schemaView.put("uploads_directory", UPLOADS);
        
        // Add database path
        String dbPath = Schema.DATABASE.tableName();
        schemaView.put("database_path", dbPath);
        
        return schemaView.toString(2); // Pretty print with 2-space indentation
    }
    
    public static void main(String[] args) {
        Database db = Database.getInstance();
        System.out.println("Database Schema:");
        System.out.println(db.toString());
        System.out.println("\n=== Testing read() method ===\n");
        
        // Example 1: Read all users (SELECT * FROM user)
        System.out.println("1. Reading all users:");
        Request allUsersRequest = new Request("user.json");
        Response allUsersResponse = db.read(allUsersRequest);
        System.out.println(allUsersResponse.toString());
        
        // Example 2: Read user by primary key
        System.out.println("\n2. Reading user with user_id = '1':");
        Request userByIdRequest = new Request("user.json").keys(
            new JSONObject().put("user_id", "1")
        );
        Response userByIdResponse = db.read(userByIdRequest);
        System.out.println(userByIdResponse.toString());
        
        // Example 3: Read users by filter (e.g., username)
        System.out.println("\n3. Reading users with username = 'admin':");
        Request userByUsernameRequest = new Request("user.json").filters(
            new JSONObject().put("username", "admin")
        );
        Response userByUsernameResponse = db.read(userByUsernameRequest);
        System.out.println(userByUsernameResponse.toString());
        
        // Example 4: Invalid table
        System.out.println("\n4. Attempting to read from non-existent table:");
        Request invalidRequest = new Request("invalid.json");
        Response invalidResponse = db.read(invalidRequest);
        System.out.println(invalidResponse.toString());
    }

}

/* 
{
    "root": {
        "user": {
            "uid1": {user attributes here},
            "uid2": {user attributes here}, ...
        },
        "user_password": {
            "uid1": encryptedPwd1,
            "uid2": encryptedPwd2,...
        },
        "user_scrolls": {
            e
        }
        ""
    }
}
*/