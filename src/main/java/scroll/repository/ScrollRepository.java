package scroll.repository;

import scroll.model.*;
import java.util.*;

/**
 * Storage port for Scroll entities.
 * The service layer depends on this interface.
 */
public interface ScrollRepository {
  ScrollId save(String title, String ownerId, String type, byte[] content);
  Optional<Scroll> findById(ScrollId id);
  List<Scroll> listAll();        
  boolean delete(ScrollId id);
}
