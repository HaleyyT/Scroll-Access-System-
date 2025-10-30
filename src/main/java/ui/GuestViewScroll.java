package ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

import org.json.JSONArray;
import org.json.JSONObject;

import internal.models.Database;
import internal.models.Schema;
import internal.query.Request;
import internal.query.Response;
import scroll.service.ScrollService;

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

        System.out.println("\n");
    }

    private static String[] makeRow(String id, JSONObject rec) {
        String title = optAny(rec, "title", "scroll_name", "name");
        String owner = optAny(rec, "ownerId", "user_id", "owner");
        //long size = rec.optLong("size_bytes", rec.optLong("size_bytes", 0));
        String type = optAny(rec, "type", "content_type", "mime");
        //return new String[] { id, title, owner, String.valueOf(size), type };
        long sizeVal = 0;
        if (rec.has("size_bytes")) {
            sizeVal = rec.optLong("size_bytes", 0);
        } else if (rec.has("sizeBytes")) {
            sizeVal = rec.optLong("sizeBytes", 0);
        } else if (rec.has("size")) {
            sizeVal = rec.optLong("size", 0);
        }

        return new String[] {
            id,                          
            title,                       
            owner,                      
            String.valueOf(sizeVal),    
            type                         
        };
    }

    public static String optAny(JSONObject o, String... keys) {
        for (String k : keys) if (o.has(k)) {
            String v = o.optString(k, null);
            if (v != null && !v.isBlank()) return v;
        }
        return "unknown";
    }

    private static void printTable(List<String[]> rows) {
        String[] headers = {"ID", "Title", "Owner", "Size", "Type"};
        int cols = headers.length;
        int[] widths = new int[cols];
    
        // Calculate the max width for each column
        for (int i = 0; i < cols; i++) widths[i] = headers[i].length();
        for (String[] r : rows)
            for (int i = 0; i < cols; i++)
                widths[i] = Math.max(widths[i], r[i] == null ? 0 : r[i].length());
    
        // Build a dynamic printf format string, like "%-10s | %-20s ..."
        StringBuilder fmt = new StringBuilder();
        for (int i = 0; i < cols; i++) {
            if (i > 0) fmt.append(" | ");
            fmt.append("%-").append(widths[i]).append("s");
        }
        fmt.append("%n");
        String format = fmt.toString();
    
        // Create a border line
        String border = "=".repeat(Arrays.stream(widths).sum() + 3 * (cols - 1));
    
        // Print header, border, and each row
        System.out.println(border);
        System.out.printf(format, (Object[]) headers);
        System.out.println(border);
        for (String[] r : rows) System.out.printf(format, (Object[]) r);
    }

    // Search for a scroll by its title, owner or by type 
    public static void searchAndFilter() {
    ScrollService svc = bootstrap.Bootstrap.scrollService();
    Scanner sc  = new java.util.Scanner(System.in);

    System.out.print("Enter search keyword (title/owner, blank for all): ");
    String keyword = sc.nextLine().trim();

    System.out.print("Filter by type (e.g. pdf, text/plain, application/pdf, blank for all): ");
    String typeInput = sc.nextLine().trim();

    // Normalize simple inputs like "pdf" or "text" -> real MIME, also allow prefixes like "application/"
    String mimeFilter = switch (typeInput.toLowerCase()) {
        case ""     -> null;
        case "pdf"  -> "application/pdf";
        case "text" -> "text/plain";
        default     -> typeInput; // accept exact or prefix (e.g., "application/")
    };

    // Initial paging/sort state
    int page = 0;
    int size = 5;
    java.util.Comparator<scroll.service.FileRow> sort = scroll.service.ScrollService.sortByTitle();

    System.out.println("\nCOMMANDS:");
    System.out.println("Move to last or next page  -  n: next page|  p: previous page");
    System.out.println("Sorting by <input>  -  s title|  s size  |  s type");
    System.out.println("Set the pageszie to view up to <n> of scrolls  -  pagesize <n>");
    System.out.println("Reset or quit  -  r: reset  |  q: quit");
    System.out.println("Scroll preview  -  preview <scroll-ID>  |  preview #<line-number(current page)>");
    while (true) {
        // Ask the service for the current page
        scroll.service.Page<scroll.service.FileRow> result = svc.list(
            keyword.isBlank() ? null : keyword, // search across fields (title/owner/etc.)
            null,                      
            mimeFilter,                          // exact or prefix (null for no filter)
            sort,                                // current sort
            new scroll.service.PageRequest(page, size)
        );

        // Render the returned slice
        var tc = new scroll.service.TableController(result.content());
        tc.setPageSize(size);
        ui.TableView.renderPage(tc);

        // Print true totals using Page<T> meta
        System.out.printf("Showing %d–%d of %d (page %d of %d) [sort=%s, size=%d]%n",
            result.content().isEmpty() ? 0 : page * size + 1,
            page * size + result.content().size(),
            result.totalElements(),
            result.page() + 1,
            Math.max(1, result.totalPages()),
            (sort == scroll.service.ScrollService.sortBySize() ? "size"
              : sort == scroll.service.ScrollService.sortByType() ? "type" : "title"),
            size
        );

        // Prompt
        System.out.print("> ");
        String cmd = sc.nextLine().trim().toLowerCase();
        if (cmd.equals("q")) break;
        if (cmd.equals("n")) { page = Math.min(page + 1, Math.max(0, result.totalPages() - 1)); continue; }
        if (cmd.equals("p")) { page = Math.max(page - 1, 0); continue; }
        if (cmd.equals("r")) { page = 0; size = 5; sort = scroll.service.ScrollService.sortByTitle(); continue; }
        if (cmd.startsWith("pagesize ")) {
            try { size = Math.max(1, Integer.parseInt(cmd.substring(9).trim())); page = 0; }
            catch (Exception ignored) {}
            continue;
        }
        // preview by ID
        if (cmd.startsWith("preview ")) {
            String arg = cmd.substring("preview ".length()).trim();
            String idToUse = null;
        
            if (arg.startsWith("#")) {
                // preview by row number on the current page
                try {
                    int row = Integer.parseInt(arg.substring(1)) - 1; 
                    var pageRows = result.content(); 
                    if (row >= 0 && row < pageRows.size()) {
                        idToUse = pageRows.get(row).id;  // FileRow.id (plain UUID string)
                    } else {
                        System.out.println("Row out of range.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Usage: preview #<row>  (e.g., preview #1)");
                }
            } else {
                // preview by explicit ID
                idToUse = arg;
            }
        
            if (idToUse != null) {
                try {
                    var p = svc.preview(new scroll.model.ScrollId(idToUse), 16 * 1024);
                    renderPreview(p);  // your pretty-printer
                } catch (Exception ex) {
                    System.out.println("Preview failed: " + ex.getMessage());
                }
            }
            continue;
        }

        if (cmd.equals("s title")) { sort = scroll.service.ScrollService.sortByTitle(); page = 0; continue; }
        if (cmd.equals("s size"))  { sort = scroll.service.ScrollService.sortBySize();  page = 0; continue; }
        if (cmd.equals("s type"))  { sort = scroll.service.ScrollService.sortByType();  page = 0; continue; }

        System.out.println("Unknown command");
    }
    }


    // --- Preview UI ---
    private static void renderPreview(scroll.service.ScrollService.Preview p) {
        System.out.println("\n==== Preview ====");
        System.out.println("ID:    " + p.id());
        System.out.println("Title: " + p.title());
        System.out.println("Owner: " + p.ownerId());
        System.out.println("Type:  " + p.mimeType());
        System.out.println("Size:  " + p.sizeBytes() + " bytes");

        // Pretty date (null-safe)
        String uploadedStr = "(unknown)";
        if (p.uploadedAt() != null) {
            uploadedStr = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                .withZone(java.time.ZoneId.systemDefault())
                .format(p.uploadedAt());
        }
        System.out.println("Uploaded: " + uploadedStr);

        // Head text limited to first 10 lines (if any)
        if (p.headText() != null && !p.headText().isBlank()) {
            System.out.println("\n------ Text snippet (first 10 lines) ------");
            String[] lines = p.headText().split("\\R", -1);
            int show = Math.min(10, lines.length);
            for (int i = 0; i < show; i++) System.out.println(lines[i]);
            if (lines.length > show) {
                System.out.println("... +" + (lines.length - show) + " more lines");
            }
        } else if (p.headBytes() != null && p.headBytes().length > 0) {
            System.out.println("\n(Binary content previewed; no text to display)");
        } else {
            System.out.println("\n(No preview content available)");
        }
        System.out.println("==== End Preview ====\n");
    }

    

    public static void main(String[] args) {
        // showAllScrolls();
        showTable();
        searchAndFilter();
    }

      
}
