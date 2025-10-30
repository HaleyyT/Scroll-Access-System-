package storage.scroll;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.json.JSONObject;

import internal.models.Database;
import internal.models.Schema;
import internal.query.Request;
import internal.query.Response;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.repository.ScrollRepository;

public class JsonScrollRepository implements ScrollRepository {
  private final Database db;
  private final Path root     = Path.of(Schema.DATABASE.tableName());     // e.g. "database"
  private final Path uploads  = root.resolve("uploads");

  public JsonScrollRepository() {
    this.db = Database.getInstance();
    try {
      Files.createDirectories(root);
      Files.createDirectories(uploads);
    } catch (IOException e) { throw new UncheckedIOException(e); }
  }



  @Override
public synchronized ScrollId save(String title, String ownerId, String type, byte[] content) {
    // Step 0: sanity checks should already happen in ScrollService.upload()
    // so we assume title, ownerId, type, content are valid.

    // Try to find an existing scroll with SAME title and SAME owner
    // from the DB. If found, UPDATE that one instead of creating new.
    Request readReq = new Request(Schema.SCROLLS.tableName());
    Response readResp = db.read(readReq);

    JSONObject all = null;
    if (readResp.isSuccess() && (readResp.getData() instanceof JSONObject obj)) {
        all = obj;
    } else {
        all = new JSONObject();
    }

    String existingId = null;
    JSONObject existingMeta = null;

    for (String sid : all.keySet()) {
        JSONObject rec = all.optJSONObject(sid);
        if (rec == null) continue;

        String recTitle   = rec.optString("title", "");
        String recOwner   = rec.optString("user_id", "");
        if (recTitle.equals(title) && recOwner.equals(ownerId)) {
            existingId = sid;
            existingMeta = rec;
            break;
        }
    }

    // We’ll write the file bytes to disk either way, so decide which ID/path to use.
    final String scrollIdStr = (existingId != null) ? existingId : UUID.randomUUID().toString();
    ScrollId scrollId = new ScrollId(scrollIdStr);

    // pick extension from MIME type
    String ext = switch (type) {
        case "text/plain"       -> ".txt";
        case "application/pdf"  -> ".pdf";
        default                 -> "";
    };
    Path blob = uploads.resolve(scrollId.value() + ext);

    try {
        // Write/overwrite the binary file on disk
        Files.write(blob, content);

        // Build / update metadata
        JSONObject newMeta = new JSONObject();

        long newUploadCount;
        if (existingMeta != null) {
            // If this scroll already exists for that (title, owner),
            // bump upload_count and keep download_count.
            long oldUploads   = existingMeta.optLong("upload_count", 1);
            long oldDownloads = existingMeta.optLong("download_count", 0);

            newUploadCount = oldUploads + 1;

            newMeta
                .put("title", title)
                .put("user_id", ownerId)
                .put("type", type)
                .put("size_bytes", content.length)
                .put("binary_path", root.relativize(blob).toString().replace('\\','/'))
                // refresh created_at to "now" since it's a new version,
                .put("created_at", Instant.now().toString())
                .put("upload_count", newUploadCount)
                .put("download_count", oldDownloads);
        } else {
            // brand new record
            newUploadCount = 1;
            newMeta
                .put("title", title)
                .put("user_id", ownerId)
                .put("type", type)
                .put("size_bytes", content.length)
                .put("binary_path", root.relativize(blob).toString().replace('\\','/'))
                .put("created_at", Instant.now().toString())
                .put("upload_count", newUploadCount)
                .put("download_count", 0);
        }

        if (existingMeta != null) {
            // UPDATE path: already have an ID in DB, so call modify()
            Request modifyReq = new Request(Schema.SCROLLS.tableName())
                .recordId(scrollId.value())
                .data(newMeta);
            Response modifyResp = db.modify(modifyReq);

            if (!modifyResp.isSuccess()) {
                throw new RuntimeException("Failed to update existing scroll metadata: " +
                    modifyResp.getMessage());
            }
        } else {
            // INSERT path: create new row with that ID
            Request createReq = new Request(Schema.SCROLLS.tableName())
                .recordId(scrollId.value())
                .data(newMeta);
            Response createResp = db.write(createReq);

            if (!createResp.isSuccess()) {
                // If DB write fails, clean up the uploaded file
                Files.deleteIfExists(blob);
                throw new RuntimeException("Failed to save scroll metadata: " +
                    createResp.getMessage());
            }
        }

        return scrollId;

    } catch (IOException e) {
        throw new UncheckedIOException(e);
    }
}




  @Override
  public synchronized Optional<Scroll> findById(ScrollId id) {
    // Read metadata from database
    Request request = new Request(Schema.SCROLLS.tableName())
        .filters(new JSONObject());
    
    Response response = db.read(request);
    
    if (!response.isSuccess() || !(response.getData() instanceof JSONObject)) {
      return Optional.empty();
    }
    
    JSONObject all = (JSONObject) response.getData();
    if (!all.has(id.value())) return Optional.empty();

    JSONObject m = all.getJSONObject(id.value());
    Path blob = root.resolve(m.getString("binary_path"));
    
    try {
      byte[] bytes = Files.readAllBytes(blob);

      // Increment download count using Database API
      long dl = m.optLong("download_count", 0);
      JSONObject updateData = new JSONObject().put("download_count", dl + 1);
      
      Request updateRequest = new Request(Schema.SCROLLS.tableName())
          .recordId(id.value())
          .data(updateData);
      
      db.modify(updateRequest);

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
    // Read all scrolls from database
    Request request = new Request(Schema.SCROLLS.tableName());
    Response response = db.read(request);
    
    if (!response.isSuccess() || !(response.getData() instanceof JSONObject)) {
      return new ArrayList<>();
    }
    
    JSONObject all = (JSONObject) response.getData();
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
    // First read the metadata to get the binary path
    Request readRequest = new Request(Schema.SCROLLS.tableName());
    Response readResponse = db.read(readRequest);
    
    if (!readResponse.isSuccess() || !(readResponse.getData() instanceof JSONObject)) {
      return false;
    }
    
    JSONObject all = (JSONObject) readResponse.getData();
    if (!all.has(id.value())) return false;
    
    JSONObject m = all.getJSONObject(id.value());
    Path blob = root.resolve(m.getString("binary_path"));
    
    try {
      // Delete the binary file
      Files.deleteIfExists(blob);
      
      // Delete the metadata from database
      Request deleteRequest = new Request(Schema.SCROLLS.tableName())
          .recordId(id.value());
      
      Response deleteResponse = db.delete(deleteRequest);
      return deleteResponse.isSuccess();
      
    } catch (IOException e) { throw new UncheckedIOException(e); }
  }

  /** Resolve the absolute path to the content file for a given scroll id. */
  private Path resolveFilePath(ScrollId id) {
    // Load the metadata from database to find binary_path
    Request request = new Request(Schema.SCROLLS.tableName());
    Response response = db.read(request);
    
    if (!response.isSuccess() || !(response.getData() instanceof JSONObject)) {
      return uploads.resolve(id.value() + ".bin");
    }
    
    JSONObject all = (JSONObject) response.getData();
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
