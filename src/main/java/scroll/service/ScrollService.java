package scroll.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.repository.ScrollRepository;

/**
 * Application service for uploading, downloading, and listing scrolls
 * Validate inputs (title/owner/type/size)
 */
public class ScrollService {
    private static final long MAX_SIZE = 1_000_000; // 1 MB demo limit
    private static final Set<String> ALLOWED = Set.of("text/plain", "application/pdf");
  
    private final ScrollRepository repo;
  
    /**
     * Construct a service with a specific repository implementation.
     *
     * @param repo storage adapter to JSON database
     */
    public ScrollService(ScrollRepository repo) {
      this.repo = repo;
    }
  
    /**
     * Upload a new scroll.
     *
     * @param title display scroll title
     * @param ownerId uploader's user id (from auth)
     * @param type content type 
     * @param content raw bytes
     * @return id of the stored scroll
     * @throws IllegalArgumentException on invalid input (unsupported type, too large, etc.)
     */
    public ScrollId upload(String title, String ownerId, String type, byte[] content) {
      if (title == null || title.isBlank()) throw new IllegalArgumentException("bad_title");
      if (ownerId == null || ownerId.isBlank()) throw new IllegalArgumentException("bad_owner");
      if (type == null || !ALLOWED.contains(type)) throw new IllegalArgumentException("unsupported_type");
      if (content == null || content.length == 0) throw new IllegalArgumentException("empty_content");
      if (content.length > MAX_SIZE) throw new IllegalArgumentException("too_large");
      return repo.save(title, ownerId, type, content);
    }
  
    /**
     * Download a previously uploaded scroll.
     *
     * @param id scroll identifier
     * @return the stored scroll including bytes
     * @throws NoSuchElementException if the id does not exist
     */
    public Scroll download(ScrollId id) {
      return repo.findById(id).orElseThrow(() -> new NoSuchElementException("not found"));
    }
  
    /**
     * List all scrolls (metadata only).
     *
     * @return list of scrolls
     */
    public List<Scroll> list() {
      return repo.listAll();
    }
}