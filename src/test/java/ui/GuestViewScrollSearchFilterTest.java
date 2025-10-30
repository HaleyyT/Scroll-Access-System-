package ui;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import internal.models.Database;
import internal.models.Schema;

class GuestViewScrollSearchFilterTest {

    private InputStream oldIn;
    private PrintStream oldOut;
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @BeforeEach
    void resetEnv() throws IOException {
        // capture stdout
        oldOut = System.out;
        System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));

        // reset stdin
        oldIn = System.in;

        // clean DB dir so list() is deterministic (empty)
        Path root = Path.of(Schema.DATABASE.tableName());
        if (Files.exists(root)) {
            Files.walk(root)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                });
        }
        Database.getInstance(); // re-create structure
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(oldOut);
        System.setIn(oldIn);
    }

    @Test
    void searchAndFilter_blank_keyword_and_type_then_quit_prints_banner_and_meta() {
        // simulate: <keyword blank>\n <type blank>\n q\n
        String input = "\n\nq\n";
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));

        // Run the interactive loop once; it should render with empty results
        GuestViewScroll.searchAndFilter();

        String s = out.toString(StandardCharsets.UTF_8);
        assertTrue(s.contains("Move to last or next page  -  n: next page|  p: previous page"),
            () -> "Should print commands banner.\n" + s);

        // Note: meta uses an en-dash between start–end
        assertTrue(s.contains("Showing 0–0 of 0 (page 1 of 1)"),
            () -> "Should show zero totals on an empty DB.\n" + s);
    }

    @Test
    void searchAndFilter_navigate_sort_resize_then_quit_on_empty_db() {
        // keyword "hello", type blank, then: n, p, s size, pagesize 2, q
        String input = "hello\n\nn\np\ns size\npagesize 2\nq\n";
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));

        GuestViewScroll.searchAndFilter();

        String s = out.toString(StandardCharsets.UTF_8);
        // still empty dataset -> meta lines should keep reporting zeros
        assertTrue(s.contains("Showing 0–0 of 0 (page 1 of 1)"),
            () -> "Should stay at zero totals after navigation/sorting on empty DB.\n" + s);

        // sanity: printed the commands banner at the top
        assertTrue(s.contains("Move to last or next page  -  n: next page|  p: previous page"));
    }

    @Test
    void searchAndFilter_filters_by_pdf_keyword_then_quit() {
        // blank keyword, type 'pdf' (should normalize to application/pdf), then q
        String input = "\n" + "pdf\n" + "q\n";
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));

        GuestViewScroll.searchAndFilter();

        String s = out.toString(StandardCharsets.UTF_8);
        assertTrue(s.contains("Move to last or next page  -  n: next page|  p: previous page"));
        assertTrue(s.contains("Showing 0–0 of 0 (page 1 of 1)"));
    }
}
