
package com.aistudymentor.backend;

import com.aistudymentor.backend.service.TextChunkingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TextChunkingServiceTest {

    private TextChunkingService service;

    @BeforeEach
    void setUp() {
        service = new TextChunkingService();
    }

    @Test
    void nullTextReturnsEmptyList() {
        assertTrue(service.chunk(null).isEmpty());
    }

    @Test
    void blankTextReturnsEmptyList() {
        assertTrue(service.chunk("   ").isEmpty());
    }

    @Test
    void shortTextReturnsSingleChunk() {
        List<String> chunks = service.chunk(
                "Java is an object-oriented language."
        );

        assertEquals(1, chunks.size());
        assertEquals(
                "Java is an object-oriented language.",
                chunks.get(0)
        );
    }

    @Test
    void longTextProducesMultipleChunks() {
        String text = "Java programming is useful. "
                .repeat(150);

        List<String> chunks = service.chunk(text);

        assertTrue(chunks.size() > 1);

        for (String chunk : chunks) {
            assertFalse(chunk.isBlank());
            assertTrue(chunk.length() <= 1000);
        }
    }

    @Test
    void chunksHaveOverlappingContent() {
        String text = "Spring Boot makes development easier. "
                .repeat(100);

        List<String> chunks = service.chunk(text);

        assertTrue(chunks.size() > 1);

        String first = chunks.get(0);
        String second = chunks.get(1);

        String firstEnding = first.substring(
                Math.max(0, first.length() - 80)
        );

        // Most words near the end of the first chunk
        // should also appear in the second.
        String[] words = firstEnding.split("\\s+");

        long sharedWords = 0;

        for (String word : words) {
            if (second.contains(word)) {
                sharedWords++;
            }
        }

        assertTrue(sharedWords > 0);
    }

    @Test
    void invalidChunkSizeThrowsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.chunk("text", 0, 0)
        );
    }

    @Test
    void invalidOverlapThrowsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.chunk("text", 100, 100)
        );
    }

    @Test
    void customChunkSizeWorks() {
        String text = "One two three four five six seven "
                .repeat(20);

        List<String> chunks = service.chunk(
                text,
                100,
                20
        );

        assertTrue(chunks.size() > 1);

        for (String chunk : chunks) {
            assertTrue(chunk.length() <= 100);
        }
    }
}
