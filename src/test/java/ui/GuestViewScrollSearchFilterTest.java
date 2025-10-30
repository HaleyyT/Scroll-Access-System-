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

    static class StubScrollRepository implements scroll.repository.ScrollRepository {
        private final java.util.Map<String, scroll.model.Scroll> byId = new java.util.HashMap<>();

        // helper for tests to seed rows
        void put(scroll.model.Scroll s) {
            byId.put(s.id().value(), s);
        }

        @Override
        public scroll.model.ScrollId save(String title, String ownerId, String type, byte[] content) {
            throw new UnsupportedOperationException("not needed for these tests");
        }

        @Override
        public java.util.Optional<scroll.model.Scroll> findById(scroll.model.ScrollId id) {
            return java.util.Optional.ofNullable(byId.get(id.value()));
        }

        @Override
        public java.util.List<scroll.model.Scroll> listAll() {
            // return all Scrolls
            return new java.util.ArrayList<>(byId.values());
        }

        @Override
        public boolean delete(scroll.model.ScrollId id) {
            throw new UnsupportedOperationException("not needed for these tests");
        }

        @Override
        public byte[] readFileHead(scroll.model.ScrollId id, int maxBytes) {
            scroll.model.Scroll s = byId.get(id.value());
            if (s == null) return new byte[0];
            byte[] full = s.content();
            if (full == null) return new byte[0];
            int n = Math.min(maxBytes, full.length);
            byte[] head = new byte[n];
            System.arraycopy(full, 0, head, 0, n);
            return head;
        }
    }

    /**
     * Stub ScrollService:
     * - override list(...) to return a fixed page of FileRow(s)
     * - override preview(...) to return a deterministic Preview
     *
     * Extend the real ScrollService so other methods/constructor still work.
     */
    static class StubScrollService extends scroll.service.ScrollService {

        private final java.util.List<scroll.service.FileRow> rows;

        StubScrollService(
                scroll.repository.ScrollRepository repo,
                java.util.List<scroll.service.FileRow> rows
        ) {
            super(repo);
            this.rows = rows;
        }

        @Override
        public scroll.service.Page<scroll.service.FileRow> list(
                String search,
                String ownerFilter,
                String mimePrefix,
                java.util.Comparator<scroll.service.FileRow> sort,
                scroll.service.PageRequest req
        ) {
            // Ignore filtering/sorting/paging for these tests.
            // Always return all rows as page 0 of 1.
            return new scroll.service.Page<>(
                rows,
                0,                          // page index
                req.size(),                 // requested size
                rows.size(),                // totalElements
                1                           // totalPages
            );
        }

        @Override
        public scroll.service.ScrollService.Preview preview(
                scroll.model.ScrollId id,
                int headLimit
        ) {
            // Return a fake preview. This is what renderPreview() will print.
            return new scroll.service.ScrollService.Preview(
                id.value(),                                   // id
                "Test Title",                                 // title
                "U1",                                         // ownerId
                "application/pdf",                            // mimeType
                999L,                                         // sizeBytes
                java.time.Instant.parse("2025-10-30T12:00:00Z"), // uploadedAt
                "Hello\nWorld\n".getBytes(StandardCharsets.UTF_8), // headBytes
                "Hello\nWorld\n"                              // headText
            );
        }
    }

    // Cover preview branches
    @Test
    void preview_by_row_number_happy_path_prints_preview_block() {
        // Simulated user input:
        // 1) ""  (keyword blank)
        // 2) ""  (type blank)
        // 3) "preview #1"  -> ask to preview first row in the current page
        // 4) "q"           -> exit loop
        String script = "\n\npreview #1\nq\n";
        java.util.Scanner fakeScanner = new java.util.Scanner(
            new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8))
        );

        // FileRow shown in the table/page
        scroll.service.FileRow row0 = new scroll.service.FileRow(
            "abc123",
            "Some Scroll",
            "U1",
            123L,
            "application/pdf"
        );

        // Build repo with a Scroll that matches that FileRow
        StubScrollRepository repo = new StubScrollRepository();
        repo.put(new scroll.model.Scroll(
            new scroll.model.ScrollId("abc123"),
            "Some Scroll",
            "U1",
            123L,
            "application/pdf",
            "Hello\nWorld\n".getBytes(StandardCharsets.UTF_8),
            java.time.Instant.parse("2025-10-30T12:00:00Z")
        ));

        // Service uses our stubbed repo + our one row
        StubScrollService svc = new StubScrollService(
            repo,
            java.util.List.of(row0)
        );

        out.reset();

        // Call the new overload (svc, scanner)
        GuestViewScroll.searchAndFilter(svc, fakeScanner);

        String s = out.toString(StandardCharsets.UTF_8);

        // We expect it to render the preview block
        assertTrue(
            s.contains("==== Preview ===="),
            () -> "Expected preview header.\n" + s
        );
        assertTrue(
            s.contains("ID:    abc123"),
            () -> "Expected preview to show ID from FileRow.\n" + s
        );
        assertTrue(
            s.contains("Title: Test Title"),
            () -> "Expected preview to show the StubScrollService preview title.\n" + s
        );
        assertTrue(
            s.contains("Uploaded:"),
            () -> "Expected Uploaded: line from renderPreview().\n" + s
        );
        assertTrue(
            s.contains("Showing"),
            () -> "Should still print the 'Showing X–Y of Z' pagination line.\n" + s
        );
    }

    @Test
    void preview_by_row_number_out_of_range_prints_warning_and_no_preview() {
        // Ask for row #5 but we only have 1 row -> should print "Row out of range."
        String script = "\n\npreview #5\nq\n";
        java.util.Scanner fakeScanner = new java.util.Scanner(
            new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8))
        );

        scroll.service.FileRow row0 = new scroll.service.FileRow(
            "abc123",
            "Only Scroll",
            "U1",
            123L,
            "application/pdf"
        );

        StubScrollRepository repo = new StubScrollRepository();
        repo.put(new scroll.model.Scroll(
            new scroll.model.ScrollId("abc123"),
            "Only Scroll",
            "U1",
            123L,
            "application/pdf",
            "body".getBytes(StandardCharsets.UTF_8),
            java.time.Instant.parse("2025-10-30T12:00:00Z")
        ));

        StubScrollService svc = new StubScrollService(
            repo,
            java.util.List.of(row0)
        );

        out.reset();

        GuestViewScroll.searchAndFilter(svc, fakeScanner);

        String s = out.toString(StandardCharsets.UTF_8);

        // Should warn and NOT print preview
        assertTrue(
            s.contains("Row out of range."),
            () -> "Expected 'Row out of range.' when user asked preview #5.\n" + s
        );
        assertTrue(
            !s.contains("==== Preview ===="),
            () -> "Should not render preview if row is invalid.\n" + s
        );
        assertTrue(
            s.contains("Showing"),
            () -> "Expected pagination line to still appear.\n" + s
        );
    }

    @Test
    void preview_with_bad_row_number_prints_usage_message() {
        // "#x" triggers NumberFormatException branch -> should print usage hint
        String script = "\n\npreview #x\nq\n";
        java.util.Scanner fakeScanner = new java.util.Scanner(
            new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8))
        );

        scroll.service.FileRow row0 = new scroll.service.FileRow(
            "abc123",
            "Only Scroll",
            "U1",
            123L,
            "application/pdf"
        );

        StubScrollRepository repo = new StubScrollRepository();
        repo.put(new scroll.model.Scroll(
            new scroll.model.ScrollId("abc123"),
            "Only Scroll",
            "U1",
            123L,
            "application/pdf",
            "bytes".getBytes(StandardCharsets.UTF_8),
            java.time.Instant.parse("2025-10-30T12:00:00Z")
        ));

        StubScrollService svc = new StubScrollService(
            repo,
            java.util.List.of(row0)
        );

        out.reset();

        GuestViewScroll.searchAndFilter(svc, fakeScanner);

        String s = out.toString(StandardCharsets.UTF_8);

        // Should show usage line
        assertTrue(
            s.contains("Usage: preview #<row>"),
            () -> "Expected usage hint for non-numeric row.\n" + s
        );
        // and should NOT show preview block
        assertTrue(
            !s.contains("==== Preview ===="),
            () -> "Should not render preview if row index isn't a number.\n" + s
        );
    }

    
}
