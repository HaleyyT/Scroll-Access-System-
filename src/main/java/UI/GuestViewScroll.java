package UI;

import org.json.JSONArray;
import org.json.JSONObject;

import internal.models.Database;
import internal.models.Schema;
import internal.query.Request;
import internal.query.Response;

public class GuestViewScroll {
        public static void showAllScrolls() {
        Database db = Database.getInstance();
        Request req = new Request(Schema.SCROLLS.tableName());
        Response resp = db.read(req);

        System.out.println(resp.toString());
    }


    public static void showTable() {
        Database db = Database.getInstance();
        Request req = new Request(Schema.SCROLLS.tableName());
        Response resp = db.read(req);

        JSONObject root = new JSONObject(resp.toString());
        JSONArray data = root.optJSONArray("data");

        if (data == null || data.isEmpty()) {
            System.out.println("No scrolls found.");
            return;
        }

        System.out.println("""
            ==================================================
                                Guest Scrolls
            ==================================================
            Scroll ID       | Title           | Owner ID
            --------------------------------------------------
            """);

        for (int i = 0; i < data.length(); i++) {
            JSONObject item = data.getJSONObject(i);
            String id = item.optString("id", "-");
            String title = item.optString("title", "-");
            String ownerId = item.optString("ownerId", "-");

            System.out.println(id + " | " + title + " | " + ownerId);
        }

        System.out.println("==================================================");
    }

    public static void main(String[] args) {
        showAllScrolls();
        showTable();
    }
}
