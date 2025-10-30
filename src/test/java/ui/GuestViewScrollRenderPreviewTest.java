package ui;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import scroll.service.ScrollService;

public class GuestViewScrollRenderPreviewTest {

    private String invokeRenderPreview(ScrollService.Preview p) throws Exception {
        // capture System.out
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buf));

        try {
            // reflectively call private static renderPreview(Preview)
            Method m = GuestViewScroll.class.getDeclaredMethod(
                "renderPreview",
                scroll.service.ScrollService.Preview.class
            );
            m.setAccessible(true);
            m.invoke(null, p); // static method, so null instance

        } finally {
            System.setOut(originalOut);
        }

        return buf.toString();
    }

    @Test
    void renderPreview_prints_text_preview_block() throws Exception {
        // Build a Preview with headText and uploadedAt
        ScrollService.Preview prev = new ScrollService.Preview(
            "scroll-123",
            "Ancient Wisdom",
            "U1",
            "text/plain",
            120L,
            Instant.parse("2025-10-30T05:10:00Z"),
            "Line 1\nLine 2\nLine 3\n".getBytes(),
            "Line 1\nLine 2\nLine 3\n"
        );

        String out = invokeRenderPreview(prev);

        // Basic fields
        assertTrue(out.contains("ID:    scroll-123"), "should print ID");
        assertTrue(out.contains("Title: Ancient Wisdom"), "should print title");
        assertTrue(out.contains("Owner: U1"), "should print owner");
        assertTrue(out.contains("Type:  text/plain"), "should print mime");
        assertTrue(out.contains("Size:  120 bytes"), "should print size in bytes");

        // Date formatting: "Uploaded: yyyy-MM-dd HH:mm"
        // We'll just assert it contains the yyyy-MM-dd part to avoid timezone flakiness
        assertTrue(out.contains("Uploaded:"), "should show Uploaded:");
        assertTrue(out.contains("2025-10-30"), "should include the date");

        // Text snippet block
        assertTrue(out.contains("------ Text snippet (first 10 lines) ------"));
        assertTrue(out.contains("Line 1"));
        assertTrue(out.contains("Line 2"));
        assertTrue(out.contains("Line 3"));
    }

    @Test
    void renderPreview_handles_binary_only() throws Exception {
        // headText is null, headBytes non-empty
        ScrollService.Preview prev = new ScrollService.Preview(
            "bin-999",
            "secret.bin",
            "U2",
            "application/pdf",
            4096L,
            Instant.parse("2025-10-30T06:00:00Z"),
            new byte[]{0x01, 0x02, 0x03},
            null
        );

        String out = invokeRenderPreview(prev);

        assertTrue(out.contains("ID:    bin-999"));
        assertTrue(out.contains("Title: secret.bin"));
        assertTrue(out.contains("Owner: U2"));
        assertTrue(out.contains("Type:  application/pdf"));
        assertTrue(out.contains("Size:  4096 bytes"));

        // Binary fallback
        assertTrue(out.contains("Binary content previewed; no text to display"),
                   "should mention binary preview fallback");
    }

    @Test
    void renderPreview_handles_no_preview_content() throws Exception {
        // no headBytes, no headText
        ScrollService.Preview prev = new ScrollService.Preview(
            "empty-1",
            "emptyfile",
            "U9",
            "application/pdf",
            0L,
            null,          // uploadedAt unknown
            new byte[0],
            null
        );

        String out = invokeRenderPreview(prev);

        assertTrue(out.contains("ID:    empty-1"));
        assertTrue(out.contains("Title: emptyfile"));

        // Uploaded should show "(unknown)" if null
        assertTrue(out.contains("Uploaded: (unknown)"));

        // no preview content
        assertTrue(out.contains("(No preview content available)"));
    }
}
