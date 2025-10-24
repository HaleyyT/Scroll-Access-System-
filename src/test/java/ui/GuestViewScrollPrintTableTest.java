package ui;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GuestViewScrollPrintTableTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private PrintStream oldOut;

    @BeforeEach
    void hookStdout() {
        oldOut = System.out;
        System.setOut(new PrintStream(out));
    }

    @AfterEach
    void restoreStdout() {
        System.setOut(oldOut);
    }

    @SuppressWarnings("unchecked")
    private void invokePrintTable(List<String[]> rows) throws Exception {
        Method m = GuestViewScroll.class.getDeclaredMethod("printTable", List.class);
        m.setAccessible(true);
        m.invoke(null, rows);
    }

    @Test
    void prints_headers_and_all_rows() throws Exception {
        var rows = List.of(
            new String[]{"1", "Hello", "U1", "2", "text/plain"},
            new String[]{"2", "Doc",   "U2", "3", "application/pdf"}
        );

        invokePrintTable(rows);

        String s = out.toString();
        // headers
        assertTrue(s.contains("ID"), "Header ID should be printed");
        assertTrue(s.contains("Title"), "Header Title should be printed");
        assertTrue(s.contains("Owner"), "Header Owner should be printed");
        assertTrue(s.contains("Size"), "Header Size should be printed");
        assertTrue(s.contains("Type"), "Header Type should be printed");

        // row contents
        assertTrue(s.contains("1"), "First row ID should appear");
        assertTrue(s.contains("Hello"));
        assertTrue(s.contains("U1"));
        assertTrue(s.contains("text/plain"));

        assertTrue(s.contains("2"), "Second row ID should appear");
        assertTrue(s.contains("Doc"));
        assertTrue(s.contains("U2"));
        assertTrue(s.contains("application/pdf"));

        // has column separators
        assertTrue(s.contains(" | "), "Should include column separators");
        // has a border line of '='
        assertTrue(s.contains("===="), "Should include a border line");
    }
    
}
