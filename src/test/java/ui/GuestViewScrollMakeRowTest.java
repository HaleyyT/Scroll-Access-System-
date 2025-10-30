package ui;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;

import org.json.JSONObject;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class GuestViewScrollMakeRowTest {

    private String[] callMakeRow(String id, JSONObject rec) throws Exception {
        Method m = GuestViewScroll.class.getDeclaredMethod("makeRow", String.class, JSONObject.class);
        m.setAccessible(true);
        try {
            return (String[]) m.invoke(null, id, rec);
        } catch (InvocationTargetException ite) {
            if (ite.getTargetException() instanceof RuntimeException) throw (RuntimeException) ite.getTargetException();
            throw ite;
        }
    }

    @Test
    void picks_primary_fields_when_present() throws Exception {
        JSONObject rec = new JSONObject()
                .put("title", "Hello")
                .put("user_id", "U1")
                .put("sizeBytes", 42)
                .put("type", "text/plain");
        String[] row = callMakeRow("abc", rec);

        System.out.println(Arrays.toString(row));
        assertArrayEquals(new String[]{"abc", "Hello", "U1", "42", "text/plain"}, row);
    }

    @Test
    void falls_back_to_aliases_when_primary_missing() throws Exception {
        // title -> scroll_name -> name
        // owner -> ownerId|owner_id|owner
        // size  -> sizeBytes|size
        // type  -> type|content_type|mime
        JSONObject rec = new JSONObject()
                .put("scroll_name", "Doc1")
                .put("owner", "U2")
                .put("size", 7)
                .put("mime", "application/pdf");
        String[] row = callMakeRow("id-1", rec);

        assertArrayEquals(new String[]{"id-1", "Doc1", "U2", "7", "application/pdf"}, row);
    }

    @Test
    void unknown_when_all_fields_missing_or_blank() throws Exception {
        JSONObject rec = new JSONObject()
                .put("title", "")         // blank should be ignored -> unknown
                .put("ownerId", "   ")    // blank should be ignored -> unknown
                .put("type", "");         // blank should be ignored -> unknown
        // size defaults to 0 if both sizeBytes and size are missing
        String[] row = callMakeRow("X", rec);

        assertEquals("X", row[0]);
        assertEquals("unknown", row[1]); // title
        assertEquals("unknown", row[2]); // owner
        assertEquals("0", row[3]);       // size
        assertEquals("unknown", row[4]); // type
    }

    @Test
    void prefers_sizeBytes_over_size_when_both_present() throws Exception {
        JSONObject rec = new JSONObject()
                .put("size_bytes", 1000)
                .put("size", 2);
        String[] row = callMakeRow("S", rec);

        assertEquals("1000", row[3], "size should come from sizeBytes when present");
    }
}
