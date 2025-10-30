package scroll.repository;

import java.util.List;
import java.util.Optional;

import scroll.model.Scroll;
import scroll.model.ScrollId;

/**
 * Storage port for Scroll entities.
 * The service layer depends on this interface.
 */
public interface ScrollRepository {
  ScrollId save(String title, String ownerId, String type, byte[] content);
  Optional<Scroll> findById(ScrollId id);
  List<Scroll> listAll();        
  boolean delete(ScrollId id);


  /** Read the first `maxBytes` of the blob without incrementing download_count. */
  default byte[] readFileHead(ScrollId id, int maxBytes) {
    throw new UnsupportedOperationException("readFileHead not implemented");

  }

  
}