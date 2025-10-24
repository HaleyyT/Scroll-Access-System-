package ui;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import scroll.service.FileRow;
import scroll.service.TableController;

class TableViewTest {

    @Test
    void renderPage_prints_headers_and_rows_and_footer() {
        var rows = List.of(
            new FileRow("1","Hello","U1",2,"text/plain"),
            new FileRow("2","Doc","U2",3,"application/pdf")
        );
        var tc = new TableController(rows);
        tc.setPageSize(5);

        var baos = new ByteArrayOutputStream();
        PrintStream oldOut = System.out;
        try {
            System.setOut(new PrintStream(baos));
            TableView.renderPage(tc);
        } finally {
            System.setOut(oldOut);
        }

        String out = baos.toString();
        assertTrue(out.contains("ID"));
        assertTrue(out.contains("Title"));
        assertTrue(out.contains("Owner"));
        assertTrue(out.contains("Type"));
        assertTrue(out.contains("Hello"));
        assertTrue(out.contains("application/pdf"));
        assertTrue(out.contains("Showing "), "footer present");
    }
}
