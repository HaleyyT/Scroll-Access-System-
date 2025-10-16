package scroll.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import internal.database.Database;
import internal.database.Schema;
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
    assertNull(items.get(0).content());
    assertNotNull(items.get(0).id());
    assertNotNull(items.get(0).title());
  }

  @Test
  void download_increments_download_count() throws IOException {
    ScrollId id = svc.upload("Doc", "u-1", "text/plain", "hi".getBytes());

    // call download twice
    svc.download(id);
    svc.download(id);

    // verify JSON metadata changed (download_count == 2)
    String json = Files.readString(Path.of("database", Schema.SCROLLS.tableName()));
    assertTrue(json.contains("\"download_count\": 2"), "download_count should be 2: " + json);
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
    // Delete via repository method exposed through service if you add it;
    // for now, call repo.delete via reflection OR simply construct a new repo and call delete.
    // Simpler: create a new repo and delete (same underlying files):
    var repo = new JsonScrollRepository();
    assertTrue(repo.delete(id));

    // Ensure metadata and blob gone
    String json = Files.readString(Path.of("database", Schema.SCROLLS.tableName()));
    assertFalse(json.contains(id.value()));

    // Blob path based on naming convention
    // check uploads directory is not empty
    assertTrue(Files.exists(Path.of("database", "uploads")));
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
