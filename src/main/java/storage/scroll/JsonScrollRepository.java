package storage.scroll;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files; //enum (DATABASE, SCROLLS, etc.)
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.json.JSONObject;

import internal.models.Schema;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.repository.ScrollRepository;

public class JsonScrollRepository implements ScrollRepository {
  private final Path root     = Path.of(Schema.DATABASE.tableName());     // e.g. "database"
  private final Path table    = root.resolve(Schema.SCROLLS.tableName()); // e.g. "scroll.json"
  private final Path uploads  = root.resolve("uploads");

  public JsonScrollRepository() {
    try {
      Files.createDirectories(root);
      Files.createDirectories(uploads);
      if (Files.notExists(table)) Files.writeString(table, "{}");
    } catch (IOException e) { throw new UncheckedIOException(e); }
  }

  @Override
  public synchronized ScrollId save(String title, String ownerId, String type, byte[] content) {
    ScrollId id = new ScrollId(UUID.randomUUID().toString());
    String ext = switch (type) {
      case "text/plain" -> ".txt";
      case "application/pdf" -> ".pdf";
      default -> "";
    };
    Path blob = uploads.resolve(id.value() + ext);

    try {
      //1 Write bytes, then metadata points to an existing file.
      Files.write(blob, content);

      // 2. Load existing scroll.json
      JSONObject all = readJson(table);

      // 3. Build metadata for this scroll row
      JSONObject m = new JSONObject()
          .put("title", title)
          .put("user_id", ownerId) //change from owner_id -> user_id for innerjoin db
          .put("type", type)
          .put("size_bytes", content.length)
          .put("binary_path", root.relativize(blob).toString().replace('\\','/'))
          .put("created_at", Instant.now().toString())
          .put("upload_count", 1)
          .put("download_count", 0);

      // 4. Insert into the table using the scroll ID as the key
      all.put(id.value(), m);

      // 5. Save scroll.json atomically
      writeJsonAtomic(table, all);

      return id;

    } catch (IOException e) { throw new UncheckedIOException(e); }
  }

  @Override
  public synchronized Optional<Scroll> findById(ScrollId id) {
    JSONObject all = readJson(table);
    if (!all.has(id.value())) return Optional.empty();

    JSONObject m = all.getJSONObject(id.value());
    Path blob = root.resolve(m.getString("binary_path"));
    try {
      byte[] bytes = Files.readAllBytes(blob);

      // Count only successful downloads
      long dl = m.optLong("download_count", 0);
      m.put("download_count", dl + 1);
      writeJsonAtomic(table, all);

      return Optional.of(new Scroll(
          id,
          m.getString("title"),
          m.getString("user_id"),
          m.getLong("size_bytes"),
          m.getString("type"),
          bytes,
          java.time.Instant.parse(m.getString("created_at"))
      ));
    } catch (IOException e) { throw new UncheckedIOException(e); }
  }

  @Override
  public synchronized List<Scroll> listAll() {
    JSONObject all = readJson(table);
    List<Scroll> out = new ArrayList<>();
    for (String sid : all.keySet()) {
      JSONObject m = all.getJSONObject(sid);
      out.add(new Scroll(
          new ScrollId(sid),
          m.getString("title"),
          m.getString("user_id"),
          m.getLong("size_bytes"),
          m.getString("type"),
          null,  // no content 
          java.time.Instant.parse(m.getString("created_at"))
      ));
    }
    return out;
  }

  @Override
  public synchronized boolean delete(ScrollId id) {
    JSONObject all = readJson(table);
    if (!all.has(id.value())) return false;
    JSONObject m = all.getJSONObject(id.value());
    Path blob = root.resolve(m.getString("binary_path"));
    try {
      Files.deleteIfExists(blob);
      all.remove(id.value());
      writeJsonAtomic(table, all);
      return true;
    } catch (IOException e) { throw new UncheckedIOException(e); }
  }

  // helpers
  private static JSONObject readJson(Path f) {
    try { return new JSONObject(Files.readString(f)); }
    catch (IOException e) { throw new UncheckedIOException(e); }
  }
  private static void writeJsonAtomic(Path f, JSONObject obj) throws IOException {
    Path tmp = Files.createTempFile(f.getParent(), f.getFileName().toString(), ".tmp");
    Files.writeString(tmp, obj.toString(2));
    Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
  }


  /** Resolve the absolute path to the content file for a given scroll id. */
  private Path resolveFilePath(ScrollId id) {
    // Load the table to find binary_path if present
    JSONObject all = readJson(table);
    JSONObject m = all.optJSONObject(id.value());
    if (m != null) {
        // 1) Prefer the stored path
        String rel = m.optString("binary_path", "").trim();
        if (!rel.isEmpty()) {
            return root.resolve(rel);
        }
        // 2) Fall back to inferring by MIME type if binary_path is missing
        String type = m.optString("type", "");
        String ext = switch (type) {
            case "text/plain"       -> ".txt";
            case "application/pdf"  -> ".pdf";
            default                 -> ".bin";
        };
        return uploads.resolve(id.value() + ext);
    }

    // 3) If no metadata record exists, fall back to a generic .bin in uploads
    return uploads.resolve(id.value() + ".bin");
  }


  // Preview helper: read only the head of the file (no counter increment)
  @Override
  public byte[] readFileHead(ScrollId id, int maxBytes) {
      Path file = resolveFilePath(id);
      if (!Files.exists(file)) return new byte[0];
      try (var in = Files.newInputStream(file)) {
          int n = Math.max(0, Math.min(maxBytes, 1 << 20)); // cap to 1MB
          return in.readNBytes(n);
      } catch (IOException e) {
          return new byte[0];
      }

  }




}
