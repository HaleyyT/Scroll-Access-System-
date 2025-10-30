package scroll.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.NoSuchElementException;

import org.json.JSONObject;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import internal.models.Database;
import internal.models.Schema;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import storage.scroll.JsonScrollRepository;

class ScrollServiceTest {

  private ScrollService svc;

  @BeforeEach
  void setup() throws IOException {
    // Ensure a clean database/ directory before every test
    Path root = Path.of(Schema.DATABASE.tableName()); // "database"
    if (Files.exists(root)) {
      deleteRecursively(root);
    }
    // Bootstrap DB + wire the JSON repo
    Database.getInstance(); // creates fresh database/, scroll.json, uploads/
    svc = new ScrollService(new JsonScrollRepository());
  }

  @Test
  void roundtrip_upload_then_download() {
    ScrollId id = svc.upload("Doc", "u-1", "text/plain", "hi".getBytes());
    Scroll sc = svc.download(id);

    assertEquals("Doc", sc.title());
    assertEquals("u-1", sc.ownerId());
    assertEquals(2, sc.sizeBytes());
    assertEquals("text/plain", sc.type());
    assertArrayEquals("hi".getBytes(), sc.content());
  }

  @Test
  void list_returns_metadata_without_bytes() {
    svc.upload("A", "u-1", "text/plain", "x".getBytes());
    svc.upload("B", "u-2", "text/plain", "y".getBytes());

    var items = svc.list();
    assertEquals(2, items.size());
    assertNull(items.get(0).content(), "list() must not include blob bytes");
    assertNotNull(items.get(0).id());
    assertNotNull(items.get(0).title());
  }

  @Test
  void download_increments_download_count() throws IOException {
    ScrollId id = svc.upload("Doc", "u-1", "text/plain", "hi".getBytes());

    // call download twice
    svc.download(id);
    svc.download(id);

    // verify JSON metadata changed (download_count == 2) — parse JSON instead of string-contains
    String json = Files.readString(Path.of("database", Schema.SCROLLS.tableName()));
    JSONObject root = new JSONObject(json);
    // your DB can be either {"data": {...}} or the table directly
    JSONObject table = root.has("data") && root.opt("data") instanceof JSONObject
        ? root.getJSONObject("data")
        : root;
    JSONObject rec = table.getJSONObject(id.value());
    assertEquals(2, rec.getInt("download_count"));
  }

  @Test
  void rejects_unsupported_type() {
    var ex = assertThrows(IllegalArgumentException.class,
        () -> svc.upload("Bad", "u-1", "image/gif", new byte[]{1}));
    assertEquals("unsupported_type", ex.getMessage());
  }

  @Test
  void rejects_too_large() {
    byte[] big = new byte[1_000_001]; // 1 byte over the 1MB limit
    var ex = assertThrows(IllegalArgumentException.class,
        () -> svc.upload("Big", "u-1", "text/plain", big));
    assertEquals("too_large", ex.getMessage());
  }

  @Test
  void not_found_on_download() {
    assertThrows(NoSuchElementException.class,
        () -> svc.download(new ScrollId("missing-id")));
  }

  @Test
  void reject_empty_content_array() {
    var ex = assertThrows(IllegalArgumentException.class,
        () -> svc.upload("Doc", "u-1", "text/plain", new byte[0]));
    assertEquals("empty_content", ex.getMessage());
  }

  @Test
  void reject_empty_title() {
    var ex = assertThrows(IllegalArgumentException.class,
        () -> svc.upload("", "u-1", "text/plain", "x".getBytes()));
    assertEquals("bad_title", ex.getMessage());
  }

  @Test
  void reject_blank_title_spaces() {
    var ex = assertThrows(IllegalArgumentException.class,
        () -> svc.upload("   ", "u-1", "text/plain", "x".getBytes()));
    assertEquals("bad_title", ex.getMessage());
  }

  @Test
  void reject_empty_owner() {
    var ex = assertThrows(IllegalArgumentException.class,
        () -> svc.upload("Doc", "", "text/plain", "x".getBytes()));
    assertEquals("bad_owner", ex.getMessage());
  }

  @Test
  void reject_null_owner() {
    var ex = assertThrows(IllegalArgumentException.class,
        () -> svc.upload("Doc", null, "text/plain", "x".getBytes()));
    assertEquals("bad_owner", ex.getMessage());
  }

  @Test
  void delete_removes_blob_and_metadata() throws IOException {
    ScrollId id = svc.upload("Del", "u-1", "text/plain", "x".getBytes());

    // Use repo delete directly (same underlying files)
    var repo = new JsonScrollRepository();
    assertTrue(repo.delete(id));

    // Ensure metadata gone
    String json = Files.readString(Path.of("database", Schema.SCROLLS.tableName()));
    assertFalse(json.contains(id.value()));

    // Uploads directory still exists (other blobs may remain or dir kept)
    assertTrue(Files.exists(Path.of("database", "uploads")));
  }

  /// advanced list() path with search/filter/sort/paging via TableController ---
  @Test
  void list_with_search_filter_sort_and_paging() {
    // Seed a small variety
    svc.upload("Hello A", "U1", "text/plain", "a".getBytes());        // size=1
    svc.upload("Hello B", "U1", "text/plain", "ab".getBytes());       // size=2
    svc.upload("Great PDF", "U2", "application/pdf", "abc".getBytes());// size=3
    svc.upload("Another PDF", "U2", "application/pdf", "abcd".getBytes());// size=4
    svc.upload("Hello C", "U3", "text/plain", "abcde".getBytes());    // size=5

    // 1) search "hello", no owner filter, type prefix "text/", sort by size, page 0 size 2
    Page<FileRow> p1 = svc.list(
        "hello",
        null,
        "text/",
        ScrollService.sortBySize(),
        new PageRequest(0, 2)
    );
    assertEquals(3, p1.totalElements(), "3 text/plain titles include 'Hello'");
    assertEquals(2, p1.content().size(), "first page should have 2 rows");
    assertTrue(p1.content().get(0).size <= p1.content().get(1).size, "sorted by size ascending");

    // 2) page 1 (second page)
    Page<FileRow> p2 = svc.list(
        "hello",
        null,
        "text/",
        ScrollService.sortBySize(),
        new PageRequest(1, 2)
    );
    assertEquals(3, p2.totalElements());
    assertEquals(1, p2.content().size(), "only one left on second page");

    // 3) owner filter U2, type application/pdf, sort by title
    Page<FileRow> p3 = svc.list(
        null,
        "U2",
        "application/pdf",
        ScrollService.sortByTitle(),
        new PageRequest(0, 10)
    );
    assertEquals(2, p3.totalElements());
    assertTrue(p3.content().get(0).title.compareToIgnoreCase(p3.content().get(1).title) <= 0);

    // 4) type filter exact (application/pdf) vs prefix (application/)
    Page<FileRow> p4 = svc.list(
        null, null, "application/pdf", null, new PageRequest(0, 10)
    );
    Page<FileRow> p5 = svc.list(
        null, null, "application/", null, new PageRequest(0, 10)
    );
    assertEquals(2, p4.totalElements());
    assertTrue(p5.totalElements() >= p4.totalElements(), "prefix should include at least PDFs");
  }

  // helpers
  private static void deleteRecursively(Path p) throws IOException {
    if (Files.notExists(p)) return;
    Files.walk(p)
        .sorted((a, b) -> b.getNameCount() - a.getNameCount()) // delete children first
        .forEach(path -> {
          try { Files.delete(path); } catch (IOException ignored) {}
        });
  }
}
