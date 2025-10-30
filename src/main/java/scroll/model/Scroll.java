package scroll.model;

public record Scroll(
    ScrollId id,
    String   title,
    String   ownerId,
    long     sizeBytes,
    String   type,       
    byte[]   content,  
    java.time.Instant uploadedAt  
) {}
