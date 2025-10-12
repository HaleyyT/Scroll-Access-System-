import java.io.File;
import org.json.JSONArray;
import org.json.JSONObject;

public class Database {
    private final String DATABASE = "database";

    // private int table_count; // decide: know at compile time?

    private static Database instance;
    private JSONObject dbFilesystem; 

    private Database() {
        // initialisation code

        this.dbFilesystem = new JSONObject();
        // iteration 1 implementation: hardcode root db as "./database/"
        initDB(dbFilesystem, DATABASE);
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

            if (table.isDirectory()) {
                switch(fname) {
                    case "user_account":
                        System.out.println("found user_account!");
                        schemaArray.put(fname);
                        break;
                    case "account_password":
                        System.out.println("Found account_password!");
                        schemaArray.put(fname);
                        break;
                    case "account_upload":
                        System.out.println("Found account_upload");
                        schemaArray.put(fname);
                        break;
                    default:
                        System.out.println("Found something else... What is '" + fname + "'?");
                }
            } else {
                // Handle files gracefully - log warning but continue
                System.out.println("Warning: Found unexpected file in schema directory: " + fname + ". Ignoring.");
            }
        }
        this.dbFilesystem.put(path.toString(), schemaArray);
        
    }

    // add saveDB method?
    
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