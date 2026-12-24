package com.trailer.core.policy;

import com.trailer.core.domain.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DefaultEmbargoPolicyTest {

    private final Instant now = Instant.parse("2026-12-24T00:00:00Z");
    private final DefaultEmbargoPolicy policy = new DefaultEmbargoPolicy();

    private Asset asset(String id, Instant embargo) {
        return new GameplayAsset("pkg", "uri", Map.of(), embargo, "valid", "b1");
    }

    @Test
    void allowedWhenNoRestrictionsAndNoEmbargo() {
        Asset a = asset("a1", null);
        PolicyResult r = policy.apply(new EmbargoContext(
                List.of("a1"), Map.of("a1", a), Map.of(), "youtube", now));
        assertTrue(r.allowed());
        assertTrue(r.reasons().isEmpty());
    }

    @Test
    void blockedWhenAssetUnderEmbargo() {
        Asset a = asset("a1", now.plusSeconds(3600));
        PolicyResult r = policy.apply(new EmbargoContext(
                List.of("a1"), Map.of("a1", a), Map.of(), "youtube", now));
        assertFalse(r.allowed());
        assertEquals(List.of("a1"), r.reasons());
    }

    @Test
    void blockedWhenRestrictionActiveAndBlocking() {
        Asset a = asset("a1", null);
        ContentRestriction cr = new ContentRestriction("a1", RestrictionType.NDA,
                now.minusSeconds(60), now.plusSeconds(60),
                Set.of("youtube"), Severity.BLOCKING);
        PolicyResult r = policy.apply(new EmbargoContext(
                List.of("a1"), Map.of("a1", a),
                Map.of("a1", List.of(cr)), "youtube", now));
        assertFalse(r.allowed());
    }

    @Test
    void allowedWhenRestrictionIsWarning() {
        Asset a = asset("a1", null);
        ContentRestriction cr = new ContentRestriction("a1", RestrictionType.SPOILER,
                now.minusSeconds(60), now.plusSeconds(60),
                Set.of("youtube"), Severity.WARNING);
        PolicyResult r = policy.apply(new EmbargoContext(
                List.of("a1"), Map.of("a1", a),
                Map.of("a1", List.of(cr)), "youtube", now));
        assertTrue(r.allowed());
    }

    @Test
    void unknownAssetIsIgnored() {
        PolicyResult r = policy.apply(new EmbargoContext(
                List.of("missing"), Map.of(), Map.of(), "youtube", now));
        assertTrue(r.allowed());
    }
}