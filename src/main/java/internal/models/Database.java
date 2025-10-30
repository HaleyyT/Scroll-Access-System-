package internal.models;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import internal.api.DatabaseRequests;
import internal.query.JoinCondition;
import internal.query.JoinRequest;
import internal.query.Request;
import internal.query.Response;

/* PROPOSED DATABASE SCHEMA (increment 1)
 * user: {user_id: string primary key, username, email, phone_number, full_name, user_type} - let user_id = -1 for guest user
 * password: {user_id: primary key, hash: str (hash the password and unique user ID)}
 * user_scroll: {user_id primary key, scroll_id: string primary key, scroll_name, binary_path, upload_date, download_count, upload_count?}
 */

public class Database implements DatabaseRequests {
    // private int table_count; // decide: know at compile time?
    public final String UPLOADS = "uploads";

    private static Database instance;
    private JSONObject dbFilesystem;
    private String databaseRoot; 

    private Database() {
        // initialisation code

        this.dbFilesystem = new JSONObject();
        // iteration 1 implementation: hardcode root db as "./database/"
        this.databaseRoot = Schema.DATABASE.tableName();
        initDB(dbFilesystem, this.databaseRoot);
    }

    private Database(String databaseRoot) {
        // initialisation code

        this.dbFilesystem = new JSONObject();
        // iteration 1 implementation: hardcode root db as "./database/"
        this.databaseRoot = databaseRoot;
        initDB(dbFilesystem, this.databaseRoot);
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
        this.dbFilesystem.put("root", root.getPath());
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
     * <p>Supports two types of queries:</p>
     * <ul>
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
     * // Example 2: Read user by ID (using filters)
     * Request request = new Request("user.json").filters(
     *     new JSONObject().put("user_id", "123")
     * );
     * Response response = db.read(request);
     * 
     * // Example 3: Read users by multiple filters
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
        File tableFile = new File(this.databaseRoot, schema.tableName());
        JSONObject tableData = readTableFile(tableFile);
        
        if (tableData == null) {
            return new Response(false, "Error reading table file: " + schema.tableName());
        }
        
        // Get filters from request (keys are treated as filters for consistency)
        JSONObject filters = request.getFilters();
        
        // Also check keys for backward compatibility - merge into filters
        JSONObject keys = request.getKeys();
        if (keys != null && keys.length() > 0) {
            if (filters == null) {
                filters = keys;
            } else {
                // Merge keys into filters
                for (String key : keys.keySet()) {
                    filters.put(key, keys.get(key));
                }
            }
        }
        
        // Case 1: Query by filters (attributes)
        if (filters != null && filters.length() > 0) {
            return readByFilters(tableData, filters);
        }
        
        // Case 2: Return all records (SELECT * FROM table)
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

    /**
     * Performs an inner join between two tables
     * 
     * <p>Supports:</p>
     * <ul>
     *   <li>Join condition (ON clause)</li>
     *   <li>Filtering on joined data (WHERE clause)</li>
     *   <li>Field selection (SELECT specific fields)</li>
     * </ul>
     * 
     * <h4>Example:</h4>
     * 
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
     * 
     * @param request The JoinRequest containing join parameters
     * @return Response object containing success status, message, and joined data
     */
    @Override
    public Response innerJoin(JoinRequest request) {
        if (request == null) {
            return new Response(false, "JoinRequest cannot be null");
        }
        
        // Validate required fields
        String leftTableName = request.getLeftTable();
        String rightTableName = request.getRightTable();
        JoinCondition joinCondition = request.getJoinCondition();
        
        if (leftTableName == null || leftTableName.isEmpty()) {
            return new Response(false, "Left table name is required");
        }
        if (rightTableName == null || rightTableName.isEmpty()) {
            return new Response(false, "Right table name is required");
        }
        if (joinCondition == null) {
            return new Response(false, "Join condition is required");
        }
        
        // Validate tables exist in schema
        Schema leftSchema = getSchemaFromFName(leftTableName);
        Schema rightSchema = getSchemaFromFName(rightTableName);
        
        if (leftSchema == null) {
            return new Response(false, "Left table '" + leftTableName + "' does not exist in schema");
        }
        if (rightSchema == null) {
            return new Response(false, "Right table '" + rightTableName + "' does not exist in schema");
        }
        
        // Read both table files
        File leftTableFile = new File(this.databaseRoot, leftSchema.tableName());
        File rightTableFile = new File(this.databaseRoot, rightSchema.tableName());
        
        JSONObject leftTableData = readTableFile(leftTableFile);
        JSONObject rightTableData = readTableFile(rightTableFile);
        
        if (leftTableData == null) {
            return new Response(false, "Error reading left table file: " + leftSchema.tableName());
        }
        if (rightTableData == null) {
            return new Response(false, "Error reading right table file: " + rightSchema.tableName());
        }
        
        // Perform the inner join
        JSONArray joinedResults = performInnerJoin(
            leftTableData, 
            rightTableData, 
            joinCondition, 
            request.getFilters(),
            request.getSelectFields()
        );
        
        if (joinedResults.length() > 0) {
            return new Response(true, 
                "Inner join completed successfully. Found " + joinedResults.length() + " matching record(s)", 
                joinedResults);
        } else {
            return new Response(false, "No matching records found for the join operation");
        }
    }
    
    /**
     * Helper method to perform the actual inner join operation
     * Uses nested loop join algorithm
     * 
     * @param leftTable Data from the left table
     * @param rightTable Data from the right table
     * @param joinCondition How to match records between tables
     * @param filters Optional WHERE clause filters
     * @param selectFields Optional field selection
     * @return JSONArray of joined records
     */
    private JSONArray performInnerJoin(
            JSONObject leftTable, 
            JSONObject rightTable, 
            JoinCondition joinCondition,
            JSONObject filters,
            JSONArray selectFields) {
        
        JSONArray results = new JSONArray();
        String leftField = joinCondition.getLeftTableField();
        String rightField = joinCondition.getRightTableField();
        
        // Nested loop join
        for (String leftRecordId : leftTable.keySet()) {
            JSONObject leftRecord = leftTable.getJSONObject(leftRecordId);
            String leftJoinValue = leftRecord.optString(leftField, null);
            
            if (leftJoinValue == null) {
                continue; // Skip if join field doesn't exist
            }
            
            for (String rightRecordId : rightTable.keySet()) {
                JSONObject rightRecord = rightTable.getJSONObject(rightRecordId);
                String rightJoinValue = rightRecord.optString(rightField, null);
                
                if (rightJoinValue == null) {
                    continue; // Skip if join field doesn't exist
                }
                
                // Check if join condition matches
                if (leftJoinValue.equals(rightJoinValue)) {
                    // Merge the two records
                    JSONObject mergedRecord = new JSONObject();
                    
                    // Add all fields from left table
                    for (String key : leftRecord.keySet()) {
                        mergedRecord.put(key, leftRecord.get(key));
                    }
                    
                    // Add all fields from right table
                    for (String key : rightRecord.keySet()) {
                        mergedRecord.put(key, rightRecord.get(key));
                    }
                    
                    // Apply filters if provided
                    if (filters != null && filters.length() > 0) {
                        if (!matchesFilters(mergedRecord, filters)) {
                            continue; 
                        }
                    }
                    
                    // Project only selected fields if specified
                    if (selectFields != null && selectFields.length() > 0) {
                        JSONObject projectedRecord = new JSONObject();
                        for (int i = 0; i < selectFields.length(); i++) {
                            String fieldName = selectFields.getString(i);
                            if (mergedRecord.has(fieldName)) {
                                projectedRecord.put(fieldName, mergedRecord.get(fieldName));
                            }
                        }
                        results.put(projectedRecord);
                    } else {
                        results.put(mergedRecord);
                    }
                }
            }
        }
        
        return results;
    }
    
    // Check if a record matches all the given filters
    private boolean matchesFilters(JSONObject record, JSONObject filters) {
        for (String filterKey : filters.keySet()) {
            String expectedValue = filters.getString(filterKey);
            String actualValue = record.optString(filterKey, "");
            
            if (!expectedValue.equals(actualValue)) {
                return false;
            }
        }
        return true;
    }
    
    // Write data to a table file, returns true if successful
    private boolean writeTableFile(File tableFile, JSONObject data) {
        try {
            FileWriter writer = new FileWriter(tableFile);
            writer.write(data.toString(2)); // Pretty print with 2-space indentation
            writer.close();
            return true;
        } catch (IOException e) {
            System.err.println("Error writing table file: " + e.getMessage());
            return false;
        }
    }
    
    // Generate a unique ID based on existing records
    private String generateRecordId(JSONObject tableData) {
        int nextId = tableData.length() + 1;
        
        // Ensure ID is unique (handle edge case of deleted records)
        while (tableData.has(String.valueOf(nextId))) {
            nextId++;
        }
        
        return String.valueOf(nextId);
    }

    /**
     * Inserts or updates a record in the specified table (upsert operation).
     *
     * <p>How to use:</p>
     * <ul>
     *   <li>Specify the target table via {@code new Request(Schema.<TABLE>.tableName())}</li>
     *   <li>Provide the record attributes via {@link internal.query.Request#data(JSONObject)}</li>
     *   <li>Optionally provide {@link internal.query.Request#recordId(String)} to specify an ID</li>
     * </ul>
     *
     * <p>Behavior:</p>
     * <ul>
     *   <li>If no recordId provided: auto-generates a unique ID and creates a new record</li>
     *   <li>If recordId provided and exists: updates the existing record (partial update - only specified fields)</li>
     *   <li>If recordId provided but doesn't exist: creates a new record with that ID</li>
     *   <li>Persists the updated table JSON back to disk</li>
     * </ul>
     *
     * <p>Examples:</p>
     * <pre>{@code
     * Database db = Database.getInstance();
     *
     * // 1) Create a user (auto-generated ID)
     * Response createUser = db.write(
     *     new Request(Schema.USERS.tableName())
     *         .data(new JSONObject()
     *             .put("username", "john_doe")
     *             .put("email", "john@example.com")
     *             .put("phone_number", "")
     *             .put("full_name", "")
     *             .put("user_type", "customer"))
     * );
     *
     * // ID of the new user
     * String userId = createUser.getData().getString("id");
     *
     * // 2) Store a password record with a specific ID (same as userId)
     * Response createPassword = db.write(
     *     new Request(Schema.PASSWORDS.tableName())
     *         .recordId(userId)
     *         .data(new JSONObject()
     *             .put("user_id", userId)
     *             .put("hash", "hashed_password"))
     * );
     *
     * // 3) Update a user's email (partial update)
     * Response updateUser = db.write(
     *     new Request(Schema.USERS.tableName())
     *         .recordId(userId)
     *         .data(new JSONObject()
     *             .put("email", "newemail@example.com"))
     * );
     * }</pre>
     *
     * <p>Return value:</p>
     * <ul>
     *   <li>On success: {@link internal.query.Response#isSuccess()} is true and {@link internal.query.Response#getData()} contains the record plus its {@code id}</li>
     *   <li>On failure: {@code isSuccess()} is false and {@link internal.query.Response#getMessage()} describes the error</li>
     * </ul>
     *
     * @param request Request containing the target table, the record {@code data}, and an optional {@code recordId}
     * @return Response describing the outcome and, on success, the created/updated record
     */
    @Override
    public Response write(Request request) {
        if (request == null) {
            return new Response(false, "Request cannot be null");
        }
        
        String tableName = request.getTable();
        if (tableName == null || tableName.isEmpty()) {
            return new Response(false, "Table name is required");
        }
        
        JSONObject data = request.getData();
        if (data == null || data.length() == 0) {
            return new Response(false, "Data is required for write operation");
        }
        
        // Validate table exists in schema
        Schema schema = getSchemaFromFName(tableName);
        if (schema == null) {
            return new Response(false, "Table '" + tableName + "' does not exist in schema");
        }
        
        // Read the table file
        File tableFile = new File(this.databaseRoot, schema.tableName());
        JSONObject tableData = readTableFile(tableFile);
        
        if (tableData == null) {
            return new Response(false, "Error reading table file: " + schema.tableName());
        }
        
        // Generate or use provided record ID
        String recordId = request.getRecordId();
        boolean isUpdate = false;
        
        if (recordId == null || recordId.isEmpty()) {
            // No ID provided - auto-generate for new record
            recordId = generateRecordId(tableData);
        } else if (tableData.has(recordId)) {
            // ID provided and exists - this is an update
            isUpdate = true;
        }
        // else: ID provided but doesn't exist - create new record with that ID
        
        JSONObject recordData;
        if (isUpdate) {
            // Update existing record (partial update)
            JSONObject existingRecord = tableData.getJSONObject(recordId);
            for (String key : data.keySet()) {
                existingRecord.put(key, data.get(key));
            }
            recordData = existingRecord;
        } else {
            // Create new record
            recordData = data;
        }
        
        // Add/update the record
        tableData.put(recordId, recordData);
        
        // Write back to file
        if (!writeTableFile(tableFile, tableData)) {
            return new Response(false, "Error writing to table file: " + schema.tableName());
        }
        
        // Return success response with the record (including ID)
        JSONObject resultRecord = new JSONObject(recordData.toString());
        resultRecord.put("id", recordId);
        
        String action = isUpdate ? "updated" : "created";
        return new Response(true, "Record " + action + " successfully with ID: " + recordId, resultRecord);
    }

    /**
     * Updates an existing record in the specified table.
     * 
     * <p><b>Note:</b> This method is now an alias for {@link #write(Request)} with a recordId.
     * The write() method now performs upsert operations (insert or update).</p>
     *
     * <p>How to use:</p>
     * <ul>
     *   <li>Specify the target table via {@code new Request(Schema.<TABLE>.tableName())}</li>
     *   <li>Provide the target record via {@link internal.query.Request#recordId(String)}</li>
     *   <li>Provide only the fields to change via {@link internal.query.Request#data(JSONObject)}; unspecified fields are left untouched</li>
     * </ul>
     *
     * <p>Example:</p>
     * <pre>{@code
     * Database db = Database.getInstance();
     * Response r = db.modify(
     *     new Request(Schema.USERS.tableName())
     *         .recordId("1")
     *         .data(new JSONObject()
     *             .put("email", "new@example.com")
     *             .put("phone_number", "555-0123"))
     * );
     * }</pre>
     *
     * @param request Request containing the target table, the {@code recordId} and the fields to update in {@code data}
     * @return Response describing the outcome and, on success, the updated record
     */
    @Override
    public Response modify(Request request) {
        // Validate record ID is provided for modify
        if (request != null && (request.getRecordId() == null || request.getRecordId().isEmpty())) {
            return new Response(false, "Record ID is required for modify operation");
        }
        
        // Delegate to write() which now handles both insert and update
        return write(request);
    }

    /**
     * Deletes a record from the specified table.
     *
     * <p>How to use:</p>
     * <ul>
     *   <li>Specify the target table via {@code new Request(Schema.<TABLE>.tableName())}</li>
     *   <li>Provide the target record via {@link internal.query.Request#recordId(String)}</li>
     * </ul>
     *
     * <p>Behavior:</p>
     * <ul>
     *   <li>Validates that the table exists and the record is present</li>
     *   <li>Removes the record from the table</li>
     *   <li>Persists the updated table JSON back to disk</li>
     *   <li><b>Cascading Delete:</b> When deleting a user, automatically deletes related passwords and scrolls</li>
     * </ul>
     *
     * <p>Example:</p>
     * <pre>{@code
     * Database db = Database.getInstance();
     * Response r = db.delete(
     *     new Request(Schema.USERS.tableName())
     *         .recordId("1")
     * );
     * }</pre>
     *
     * <p>Return value:</p>
     * <ul>
     *   <li>On success: {@link internal.query.Response#isSuccess()} is true. No record is returned</li>
     *   <li>On failure: {@code isSuccess()} is false and {@link internal.query.Response#getMessage()} describes the error</li>
     * </ul>
     *
     * @param request Request containing the target table and {@code recordId}
     * @return Response describing the outcome of the deletion
     */
    @Override
    public Response delete(Request request) {
        if (request == null) {
            return new Response(false, "Request cannot be null");
        }
        
        String tableName = request.getTable();
        if (tableName == null || tableName.isEmpty()) {
            return new Response(false, "Table name is required");
        }
        
        String recordId = request.getRecordId();
        if (recordId == null || recordId.isEmpty()) {
            return new Response(false, "Record ID is required for delete operation");
        }
        
        // Validate table exists in schema
        Schema schema = getSchemaFromFName(tableName);
        if (schema == null) {
            return new Response(false, "Table '" + tableName + "' does not exist in schema");
        }
        
        // Read the table file
        File tableFile = new File(this.databaseRoot, schema.tableName());
        JSONObject tableData = readTableFile(tableFile);
        
        if (tableData == null) {
            return new Response(false, "Error reading table file: " + schema.tableName());
        }
        
        // Check if record exists
        if (!tableData.has(recordId)) {
            return new Response(false, "Record with ID '" + recordId + "' does not exist");
        }
        
        // Perform cascading deletes if deleting a user
        if (schema == Schema.USERS) {
            cascadeDeleteUser(recordId);
        }
        
        // Remove the record
        tableData.remove(recordId);
        
        // Write back to file
        if (!writeTableFile(tableFile, tableData)) {
            return new Response(false, "Error writing to table file: " + schema.tableName());
        }
        
        return new Response(true, "Record with ID '" + recordId + "' deleted successfully");
    }
    
    /**
     * Performs cascading delete when a user is deleted.
     * Deletes all related records in passwords and scrolls tables.
     * 
     * @param userId The user ID being deleted
     */
    private void cascadeDeleteUser(String userId) {
        // Delete from passwords table
        File passwordFile = new File(this.databaseRoot, Schema.PASSWORDS.tableName());
        JSONObject passwordData = readTableFile(passwordFile);
        if (passwordData != null && passwordData.has(userId)) {
            passwordData.remove(userId);
            writeTableFile(passwordFile, passwordData);
        }
        
        // Delete from scrolls table (all scrolls with this user_id)
        File scrollFile = new File(this.databaseRoot, Schema.SCROLLS.tableName());
        JSONObject scrollData = readTableFile(scrollFile);
        if (scrollData != null) {
            // Find and remove all scrolls belonging to this user
            JSONArray keysToRemove = new JSONArray();
            for (String scrollId : scrollData.keySet()) {
                JSONObject scroll = scrollData.getJSONObject(scrollId);
                if (scroll.has("user_id") && scroll.getString("user_id").equals(userId)) {
                    keysToRemove.put(scrollId);
                }
            }
            
            // Remove the identified scrolls
            for (int i = 0; i < keysToRemove.length(); i++) {
                scrollData.remove(keysToRemove.getString(i));
            }
            
            writeTableFile(scrollFile, scrollData);
        }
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

}