package ui;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class GuestViewScrollTest {

    @Test
    public void testOptAny_ReturnsFirstValidKey() {
        JSONObject obj = new JSONObject();
        obj.put("title", "Hello");
        obj.put("name", "Fallback");

        String result = ui.GuestViewScroll.optAny(obj, "name", "title");
        assertEquals("Fallback", result);
    }

    @Test
    public void testOptAny_ReturnsUnknownWhenNoKeysFound() {
        JSONObject obj = new JSONObject();
        String result = ui.GuestViewScroll.optAny(obj, "missing", "none");
        assertEquals("unknown", result);
    }

}
