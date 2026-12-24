package com.trailer.core.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ContentRestrictionTest {

    private final Instant now = Instant.parse("2026-12-24T00:00:00Z");

    @Test
    void activeWithinWindowAndPlatform() {
        ContentRestriction r = new ContentRestriction("a1", RestrictionType.NDA,
                now.minusSeconds(3600), now.plusSeconds(3600),
                Set.of("youtube"), Severity.BLOCKING);
        assertTrue(r.isActiveFor("youtube", now));
        assertTrue(r.isBlocking());
    }

    @Test
    void inactiveOutsideWindow() {
        ContentRestriction r = new ContentRestriction("a1", RestrictionType.NDA,
                now.plusSeconds(3600), now.plusSeconds(7200),
                Set.of("youtube"), Severity.BLOCKING);
        assertFalse(r.isActiveFor("youtube", now));
    }

    @Test
    void inactiveForOtherPlatform() {
        ContentRestriction r = new ContentRestriction("a1", RestrictionType.NDA,
                now.minusSeconds(3600), now.plusSeconds(3600),
                Set.of("youtube"), Severity.BLOCKING);
        assertFalse(r.isActiveFor("steam", now));
    }

    @Test
    void emptyAllowedPlatformsMeansAllPlatforms() {
        ContentRestriction r = new ContentRestriction("a1", RestrictionType.NDA,
                now.minusSeconds(3600), now.plusSeconds(3600),
                Set.of(), Severity.WARNING);
        assertTrue(r.isActiveFor("steam", now));
        assertFalse(r.isBlocking());
    }
}