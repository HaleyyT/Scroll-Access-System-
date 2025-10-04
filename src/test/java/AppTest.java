// src/test/java/AppTest.java
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * 
 */
public class AppTest {
    @Test void adds() {
        assertEquals(5, new App().add(2, 3));
    }
    @Test void evens() {
        assertTrue(new App().isEven(4));
        assertFalse(new App().isEven(5));
    }
    @Test void greets() {
        assertEquals("Hello, Haley", new App().greet("Haley"));
    }
}