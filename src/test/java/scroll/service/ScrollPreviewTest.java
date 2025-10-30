package scroll.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;

import internal.models.Database;
import internal.models.Schema;
import storage.scroll.JsonScrollRepository;

class ScrollPreviewTest {

    private ScrollService svc;

    private static final Path DB_DIR = Path.of(Schema.DATABASE.tableName());            // "database"
    private static final Path SCROLL_JSON = DB_DIR.resolve(Schema.SCROLLS.tableName()); // "scroll.json"

    @BeforeEach
    void setup() throws IOException {
        // clean database/
        if (Files.exists(DB_DIR)) {
            Files.walk(DB_DIR)
                 .sorted((a,b) -> b.getNameCount() - a.getNameCount())
                 .forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) {} });
        }
        Database.getInstance(); // re-init
        svc = new ScrollService(new JsonScrollRepository());
    }

}
