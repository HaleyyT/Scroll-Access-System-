import java.io.File;
import java.nio.file.Path;
import org.json.JSONArray;
import org.json.JSONObject;



public class Database {
    // private int table_count; // decide: know at compile time?
    private final String UPLOADS = "uploads";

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
        
        // if db already exists in memory
        if (root.mkdir()) {
            // createDB(root);
            System.out.printf("Successfully created db at %s\n", path);



        } else if (root.isDirectory()) {
            loadDB(root);
        } else {
            throw new Error("Failed to create a directory: " + path + "\nDo you have write permissions?");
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
        // TODO: use recursive directory 'walk' method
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
                File uploadsDir = new File(UPLOADS);
                // handle uploads directory
            } else {
                // Yet to implement how to handle directories. Delete?
                System.out.println("Warning: Found unexpected directory in database: " + fname + ". Ignoring.");
            }
        }
        this.dbFilesystem.put(path.toString(), schemaArray);
        
    }

    // add saveDB method?
    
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