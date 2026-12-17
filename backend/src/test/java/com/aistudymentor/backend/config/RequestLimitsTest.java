package com.aistudymentor.backend.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RequestLimitsTest {
    @Test
    void isolatesUsersAndResetsTheWindow() {
        var limits = new RequestLimits();
        assertTrue(limits.allow("a", 1, 3));
        assertFalse(limits.allow("a", 1, 3));
        assertTrue(limits.allow("b", 1, 3));
        assertTrue(limits.allow("a", 1, 4));
    }
}
