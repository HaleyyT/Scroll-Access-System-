package UI;

import java.util.ArrayList;
import java.util.List;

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

        String raw = resp.toString();
        // debug: print raw response if you need to inspect format
        // System.out.println(raw);

        JSONObject root;
        try {
            root = new JSONObject(raw);
        } catch (Exception e) {
            System.out.println("Failed to parse DB response as JSON: " + e.getMessage());
            return;
        }

        // try common shapes: {"data": {...}}  OR {"scrolls": {...}} OR {...table...}
        JSONObject table = null;
        if (root.has("data") && root.opt("data") instanceof JSONObject) {
            table = root.getJSONObject("data");
        } else if (root.has(Schema.SCROLLS.tableName()) && root.opt(Schema.SCROLLS.tableName()) instanceof JSONObject) {
            table = root.getJSONObject(Schema.SCROLLS.tableName());
        } else {
            // assume root itself is the table (contains scroll id keys)
            table = root;
        }

        // if table is empty but "data" could be an array, try array => convert to rows
        List<String[]> rows = new ArrayList<>();
        if (table.isEmpty()) {
            // try data as array
            if (root.has("data") && root.opt("data") instanceof JSONArray) {
                JSONArray arr = root.getJSONArray("data");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject rec = arr.optJSONObject(i);
                    if (rec == null) continue;
                    rows.add(makeRow(String.valueOf(i), rec));
                }
            }
        } else {
            for (String id : table.keySet()) {
                JSONObject rec = table.optJSONObject(id);
                if (rec == null) continue;
                rows.add(makeRow(id, rec));
            }
        }

        if (rows.isEmpty()) {
            System.out.println("No scrolls available.");
            return;
        }

        String[] headers = { "ID", "Title", "Owner", "Size", "Type" };
        int cols = headers.length;
        int[] widths = new int[cols];
        for (int i = 0; i < cols; i++) widths[i] = headers[i].length();
        for (String[] r : rows) for (int i = 0; i < cols; i++) widths[i] = Math.max(widths[i], r[i] == null ? 0 : r[i].length());

        StringBuilder fmt = new StringBuilder();
        for (int i = 0; i < cols; i++) {
            if (i > 0) fmt.append(" | ");
            fmt.append("%-").append(widths[i]).append("s");
        }
        fmt.append("%n");
        String format = fmt.toString();

        int totalLen = 0;
        for (int w : widths) totalLen += w;
        totalLen += 3 * (cols - 1);
        String border = "=".repeat(Math.max(0, totalLen));

        System.out.println(border);
        System.out.printf(format, (Object[]) headers);
        System.out.println(border);
        for (String[] r : rows) System.out.printf(format, (Object[]) r);
    }

    private static String[] makeRow(String id, JSONObject rec) {
        String title = optAny(rec, "title", "scroll_name", "name");
        String owner = optAny(rec, "ownerId", "owner_id", "owner");
        long size = rec.optLong("sizeBytes", rec.optLong("size", 0));
        String type = optAny(rec, "type", "content_type", "mime");
        return new String[] { id, title, owner, String.valueOf(size), type };
    }

    private static String optAny(JSONObject o, String... keys) {
        for (String k : keys) if (o.has(k)) {
            String v = o.optString(k, null);
            if (v != null && !v.isBlank()) return v;
        }
        return "unknown";
    }

    public static void main(String[] args) {
        // showAllScrolls();
        showTable();
    }
}
