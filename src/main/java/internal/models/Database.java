package internal.models;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import org.json.JSONArray;
import org.json.JSONObject;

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
        File[] schemaContents = path.listFiles();
        
        JSONArray schemaArray = new JSONArray();
        for (File table: schemaContents) {
            String fname = table.getName();

            if (table.isFile()) {
                Schema schemaValue = getSchemaFromFName(fname);

                if (schemaValue != null) {
                    switch(schemaValue) {
                        case USERS:
                            System.out.println("found users!");
                            schemaArray.put(fname);
                            break;
                        case SCROLLS:
                            System.out.println("Found scrolls");
                            schemaArray.put(fname);
                            break;
                        case PASSWORDS:
                            System.out.println("Found passwords");
                            schemaArray.put(fname);
                            break;
                        default:
                            // Should never reach here if getSchemaFromFName works correctly
                            break;
                    }
                } else {
                    System.out.println("Found a file not in Schema enum... What is '" + fname + "'?");
                }
            } else if (table.getName().equals(UPLOADS)) {
                // Handle uploads directory - currently just ignoring it
                System.out.println("Found uploads directory");
            } else {
                // Yet to implement how to handle directories. Delete?
                System.out.println("Warning: Found unexpected directory in database: " + fname + ". Ignoring.");
            }
        }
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
     * Returns null if the filename provided by `fname` is not a table in the scheme on disk
     */
    private Schema getSchemaFromFName(String fname) {
        for (Schema schema : Schema.values()) {
            if (schema.tableName().equals(fname)) {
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

    @Override
    public Response read(Request request) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'read'");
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
    public static void main(String[] args) {
        Database db = Database.getInstance();
        System.out.println(db.dbFilesystem.toString());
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