import org.json.JSONArray;
import org.json.JSONObject;

import internal.database.Database;

/**
 * Main application class
 *
 * Entry point for the Currency Converter application
 */

public class App {

    public static void main(String[] args) {
    }
    public int add(int a, int b) { return a + b; }
    public boolean isEven(int x) { return x % 2 == 0; }
    public String greet(String name) { return "Hello, " + name; }


    //Guest view scrolls
    public void guestViewScrolls() {
        //Get instance
        Database db = Database.getInstance();

        //Fetch scroll data
        JSONObject dbData = db.getDB();
        JSONArray scrolls = dbData.optJSONArray("scrolls"); // Adjust key based on actual implementation

        //Check if exist
        if (scrolls == null || scrolls.isEmpty()) {
            System.out.println("No scrolls available for guests to view.");
            return;
        }

        //Display
        System.out.println("Available Scrolls for Guests:");
        for (int i = 0; i < scrolls.length(); i++) {
            JSONObject scroll = scrolls.getJSONObject(i);
            String scrollId = scroll.optString("scroll_id", "Unknown ID");
            String scrollName = scroll.optString("scroll_name", "Unknown Name");
            String binaryPath = scroll.optString("binary_path", "Unknown Path");
            String uploadDate = scroll.optString("upload_date", "Unknown Date");
            int downloadCount = scroll.optInt("download_count", 0);

            System.out.printf("Scroll ID: %s, Name: %s, Path: %s, Uploaded: %s, Downloads: %d%n",
                    scrollId, scrollName, binaryPath, uploadDate, downloadCount);
        }
    }
}
