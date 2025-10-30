package scroll.service;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.repository.ScrollRepository;

/**
 * Tests for ScrollService.preview()
 */
public class ScrollPreviewTest {

    // We create a tiny subclass just so we can control list() output
    static class TestableScrollService extends ScrollService {
        private final List<Scroll> fakeList;

        TestableScrollService(ScrollRepository repo, List<Scroll> fakeList) {
            super(repo); // assuming your ScrollService has a constructor ScrollService(ScrollRepository)
            this.fakeList = fakeList;
        }

        @Override
        public List<Scroll> list() {
            return fakeList;
        }
    }

    @Test
    void preview_returns_expected_preview_for_text_file() {
        // --- Arrange ---
        ScrollRepository repo = Mockito.mock(ScrollRepository.class);

        ScrollId id = new ScrollId("scroll-123");
        Instant uploadedAt = Instant.parse("2025-10-30T05:10:00Z");

        // mock Scroll "full" (what findById() returns)
        Scroll fullScroll = Mockito.mock(Scroll.class);
        when(fullScroll.id()).thenReturn(id);
        when(fullScroll.title()).thenReturn("Ancient Wisdom");
        when(fullScroll.ownerId()).thenReturn("U1");
        when(fullScroll.type()).thenReturn("text/plain");
        when(fullScroll.sizeBytes()).thenReturn(120L);
        when(fullScroll.uploadedAt()).thenReturn(uploadedAt);

        // mock Scroll "metaOnly" (what list() will contain)
        Scroll metaOnlyScroll = Mockito.mock(Scroll.class);
        when(metaOnlyScroll.id()).thenReturn(id);
        when(metaOnlyScroll.title()).thenReturn("Ancient Wisdom");
        when(metaOnlyScroll.ownerId()).thenReturn("U1");
        when(metaOnlyScroll.type()).thenReturn("text/plain");
        when(metaOnlyScroll.sizeBytes()).thenReturn(120L);
        when(metaOnlyScroll.uploadedAt()).thenReturn(uploadedAt);

        // repo mocks
        when(repo.findById(id)).thenReturn(Optional.of(fullScroll));

        // This is what readFileHead() should return for preview
        String headText = "Line 1\nLine 2\nLine 3\n";
        byte[] headBytes = headText.getBytes(StandardCharsets.UTF_8);
        when(repo.readFileHead(eq(id), anyInt())).thenReturn(headBytes);

        // we inject metaOnlyScroll through our subclass's list()
        ScrollService svc = new TestableScrollService(repo, List.of(metaOnlyScroll));

        // --- Act ---
        ScrollService.Preview prev = svc.preview(id, /*headLimit*/ 100);

        // --- Assert ---
        assertEquals("scroll-123", prev.id(), "id should match ScrollId.value()");
        assertEquals("Ancient Wisdom", prev.title());
        assertEquals("U1", prev.ownerId());
        assertEquals("text/plain", prev.mimeType());
        assertEquals(120L, prev.sizeBytes());
        assertEquals(uploadedAt, prev.uploadedAt());

        // preview should have used repo.readFileHead(...)
        assertArrayEquals(headBytes, prev.headBytes());

        // because mimeType is text/plain, we expect decoded text, cleaned of weird control chars
        assertNotNull(prev.headText(), "headText should not be null for text/plain");
        assertTrue(prev.headText().contains("Line 1"), "expected to see first line in headText");
        assertTrue(prev.headText().contains("Line 2"), "expected to see second line in headText");
    }

    @Test
    void preview_binary_file_has_no_headText() {
        ScrollRepository repo = Mockito.mock(ScrollRepository.class);

        ScrollId id = new ScrollId("bin-999");
        Instant uploadedAt = Instant.parse("2025-10-30T06:00:00Z");

        Scroll fullBinary = Mockito.mock(Scroll.class);
        when(fullBinary.id()).thenReturn(id);
        when(fullBinary.title()).thenReturn("secret.bin");
        when(fullBinary.ownerId()).thenReturn("U2");
        when(fullBinary.type()).thenReturn("application/pdf");
        when(fullBinary.sizeBytes()).thenReturn(4096L);
        when(fullBinary.uploadedAt()).thenReturn(uploadedAt);

        Scroll metaOnlyBinary = Mockito.mock(Scroll.class);
        when(metaOnlyBinary.id()).thenReturn(id);
        when(metaOnlyBinary.title()).thenReturn("secret.bin");
        when(metaOnlyBinary.ownerId()).thenReturn("U2");
        when(metaOnlyBinary.type()).thenReturn("application/pdf");
        when(metaOnlyBinary.sizeBytes()).thenReturn(4096L);
        when(metaOnlyBinary.uploadedAt()).thenReturn(uploadedAt);

        when(repo.findById(id)).thenReturn(Optional.of(fullBinary));

        byte[] headBytes = new byte[]{0x01, 0x02, 0x03}; // fake binary
        when(repo.readFileHead(eq(id), anyInt())).thenReturn(headBytes);

        ScrollService svc = new TestableScrollService(repo, List.of(metaOnlyBinary));

        ScrollService.Preview prev = svc.preview(id, 128);

        assertEquals("bin-999", prev.id());
        assertEquals("secret.bin", prev.title());
        assertEquals("U2", prev.ownerId());
        assertEquals("application/pdf", prev.mimeType());
        assertEquals(4096L, prev.sizeBytes());
        assertEquals(uploadedAt, prev.uploadedAt());

        assertArrayEquals(headBytes, prev.headBytes());
        assertNull(prev.headText(), "Non-text content should not produce headText");
    }
}
