package com.aistudymentor.backend.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SamplingTest {
    @Test
    void includesLaterChaptersWithinBudget() {
        String sample = QuizService.sample("start" + "x".repeat(50000) + "end", 20000);
        assertTrue(sample.contains("start"));
        assertTrue(sample.contains("end"));
        assertTrue(sample.length() <= 20000);
        assertEquals("short", QuizService.sample("short", 100));
    }
}
