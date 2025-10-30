package scroll.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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

    /**
     * Delete a scroll by its ID.
     *
     * @param id scroll identifier
     * @return true if the scroll was deleted, false otherwise
     */
    public boolean delete(ScrollId id) {
      return repo.delete(id);
    }


    /** High-level list with optional search/filter/sort + paging. */
    public Page<FileRow> list(String search, String ownerFilter, String mimePrefix,
                              Comparator<FileRow> sort, PageRequest req) {
        // 1) load domain
        List<Scroll> items = repo.listAll();  

        // 2) map -> view rows  (CHOOSE the variant that matches Scroll)
        List<FileRow> rows = items.stream()
            .map(s -> new FileRow(
                s.id().value(),         
                s.title(),                
                s.ownerId(),               
                s.sizeBytes(),               
                s.type()               
            ))
            .toList();

        // 3) in-memory filter/search/sort
        TableController tc = new TableController(rows);
        tc.setPageSize(req.size());

        if (search != null && !search.isBlank()) tc.search(search);
        if (ownerFilter != null && !ownerFilter.isBlank()) tc.filterByOwner(ownerFilter);
        if (mimePrefix != null && !mimePrefix.isBlank()) tc.filterByMimePrefix(mimePrefix);

        if (sort != null) tc.sort(sort);
        tc.goToPage(req.page());

        // 4) page slice
        List<FileRow> pageRows = tc.currentPage();
        int total = tc.totalCount();
        int pages = Math.max(1, tc.pageCount());

        return new Page<>(pageRows, req.page(), req.size(), total, pages);
    }

    // handy presets
    public static Comparator<FileRow> sortByTitle() {
        return Comparator.comparing(fr -> fr.title == null ? "" : fr.title.toLowerCase(Locale.ROOT));
    }
    public static Comparator<FileRow> sortBySize()  { return Comparator.comparingLong(fr -> fr.size); }
    public static Comparator<FileRow> sortByType()  {
        return Comparator.comparing(fr -> fr.mimeType == null ? "" : fr.mimeType.toLowerCase(Locale.ROOT)); // <-- fix 3
    }

    public static record Preview(
        String id,
        String title,
        String ownerId,
        String mimeType,
        long sizeBytes,
        java.time.Instant uploadedAt,
        byte[] headBytes,
        String headText
    ) {}

    public Preview preview(ScrollId id, int headLimit) {
      // find metadata (no bytes)
      var meta = repo.findById(id).orElseThrow(() -> new java.util.NoSuchElementException("not found"));
      // Current findById likely loads bytes & increments.
      // If so, add a metadata-only path OR refactor:
      var metaOnly = list().stream()
          .filter(s -> s.id().equals(id))
          .findFirst()
          .orElseThrow(() -> new java.util.NoSuchElementException("not found"));
  
      byte[] head = repo.readFileHead(id, Math.max(64, headLimit));
      String text = null;
      if ("text/plain".equalsIgnoreCase(metaOnly.type())) {
          // decode safely (fallback to UTF-8; sanitize control chars)
          text = new String(head, java.nio.charset.StandardCharsets.UTF_8)
                      .replaceAll("\\p{Cntrl}&&[^\\n\\r\\t]", " ");
          // truncate to a reasonable line count/length if needed
          if (text.length() > headLimit) text = text.substring(0, headLimit);
      }
      return new Preview(
          metaOnly.id().value(),
          metaOnly.title(),
          metaOnly.ownerId(),
          metaOnly.type(),
          metaOnly.sizeBytes(),
          metaOnly.uploadedAt(),
          head,
          text
      );

    }
    


}


