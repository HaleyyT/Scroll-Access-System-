package ui;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import internal.models.Database;
import internal.models.Schema;

class GuestViewScrollShowTable {

    private PrintStream oldOut;
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @BeforeEach
    void hookStdoutAndCleanDb() throws IOException {
        // capture stdout
        oldOut = System.out;
        System.setOut(new PrintStream(out));

        // ensure a clean database/ just like your other tests
        Path root = Path.of(Schema.DATABASE.tableName()); // usually "database"
        if (Files.exists(root)) {
            Files.walk(root)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                    });
        }

        // Bootstrap a fresh DB (creates database/, scroll.json, uploads/)
        Database.getInstance();
    }

    @AfterEach
    void restoreStdout() {
        System.setOut(oldOut);
    }

    @Test
    void showTable_prints_no_scrolls_when_db_is_empty() {
        // With a pristine DB, there should be no scrolls to display.
        GuestViewScroll.showTable();

        String s = out.toString();
        assertTrue(s.contains("No scrolls available."),
                () -> "Expected 'No scrolls available.' but got:\n" + s);
    }
}
