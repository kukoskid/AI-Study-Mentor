
package com.aistudymentor.backend.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TextChunkingService {

    private static final int DEFAULT_CHUNK_SIZE = 1000;
    private static final int DEFAULT_OVERLAP = 200;

    public List<String> chunk(String text) {
        return chunk(
                text,
                DEFAULT_CHUNK_SIZE,
                DEFAULT_OVERLAP
        );
    }

    public List<String> chunk(
            String text,
            int chunkSize,
            int overlap
    ) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException(
                    "Chunk size must be positive"
            );
        }

        if (overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException(
                    "Overlap must be between 0 and chunkSize - 1"
            );
        }

        if (text == null || text.isBlank()) {
            return List.of();
        }

        String normalized = text
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .replaceAll("[ \\t]+", " ")
                .trim();

        List<String> chunks = new ArrayList<>();

        int start = 0;

        while (start < normalized.length()) {

            int end = Math.min(
                    start + chunkSize,
                    normalized.length()
            );

            if (end < normalized.length()) {

                int lastSpace = normalized.lastIndexOf(
                        ' ',
                        end
                );

                int lastNewline = normalized.lastIndexOf(
                        '\n',
                        end
                );

                int splitPoint = Math.max(
                        lastSpace,
                        lastNewline
                );

                // Avoid creating extremely small chunks.
                if (splitPoint > start + chunkSize / 2) {
                    end = splitPoint;
                }
            }

            String chunk = normalized
                    .substring(start, end)
                    .trim();

            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            if (end >= normalized.length()) {
                break;
            }

            int nextStart = Math.max(
                    start + 1,
                    end - overlap
            );

            // Prefer starting at a word boundary.
            if (nextStart > 0
                    && nextStart < normalized.length()) {

                char previous = normalized.charAt(
                        nextStart - 1
                );

                char current = normalized.charAt(
                        nextStart
                );

                if (!Character.isWhitespace(previous)
                        && !Character.isWhitespace(current)) {

                    int nextSpace = normalized.indexOf(
                            ' ',
                            nextStart
                    );

                    int nextNewline = normalized.indexOf(
                            '\n',
                            nextStart
                    );

                    int boundary;

                    if (nextSpace == -1) {
                        boundary = nextNewline;
                    } else if (nextNewline == -1) {
                        boundary = nextSpace;
                    } else {
                        boundary = Math.min(
                                nextSpace,
                                nextNewline
                        );
                    }

                    if (boundary != -1
                            && boundary < end) {
                        nextStart = boundary + 1;
                    }
                }
            }

            start = nextStart;
        }

        return chunks;
    }
}
