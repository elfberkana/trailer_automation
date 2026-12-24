package com.trailer.core.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class TrailerProjectTest {

    private TrailerProject newProject() {
        return new TrailerProject("Test", TrailerType.GAMEPLAY,
                LocalDate.now().plusDays(10));
    }

    @Test
    void newProjectStartsAtA1AndDraft() {
        TrailerProject p = newProject();
        assertEquals(StageCode.A1, p.getCurrentStage());
        assertEquals(ProjectStatus.DRAFT, p.getStatus());
        assertNotNull(p.getId());
    }

    @Test
    void advanceToNextStageSucceeds() {
        TrailerProject p = newProject();
        p.advanceTo(StageCode.A2);
        assertEquals(StageCode.A2, p.getCurrentStage());
    }

    @Test
    void advanceToSkippedStageThrows() {
        TrailerProject p = newProject();
        assertThrows(IllegalStateException.class, () -> p.advanceTo(StageCode.A3));
    }

    @Test
    void advanceBackwardThrows() {
        TrailerProject p = newProject();
        p.advanceTo(StageCode.A2);
        assertThrows(IllegalStateException.class, () -> p.advanceTo(StageCode.A1));
    }

    @Test
    void attachBriefRejectsNull() {
        TrailerProject p = newProject();
        assertThrows(IllegalArgumentException.class, () -> p.attachBrief(null));
    }

    @Test
    void attachBriefRejectsForeignProject() {
        TrailerProject p = newProject();
        Brief foreign = new Brief("other-project", "goal", "aud",
                java.util.List.of("m"), 30.0, "tone", java.util.List.of());
        assertThrows(IllegalStateException.class, () -> p.attachBrief(foreign));
    }

    @Test
    void attachBriefAcceptsOwnBrief() {
        TrailerProject p = newProject();
        Brief own = new Brief(p.getId(), "goal", "aud",
                java.util.List.of("m"), 30.0, "tone", java.util.List.of());
        p.attachBrief(own);
        assertSame(own, p.getBrief());
    }

    @Test
    void collectionsAreUnmodifiable() {
        TrailerProject p = newProject();
        assertThrows(UnsupportedOperationException.class,
                () -> p.getPackages().add(new AssetPackage(p.getId(), "1.0")));
        assertThrows(UnsupportedOperationException.class,
                () -> p.getVersions().add(new TrailerVersion(
                        p.getId(), "DRAFT", "uri", java.util.Map.of())));
    }
}