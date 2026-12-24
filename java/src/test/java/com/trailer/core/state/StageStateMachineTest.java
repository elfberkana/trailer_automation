package com.trailer.core.state;

import com.trailer.core.domain.*;
import com.trailer.core.policy.PolicyResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StageStateMachineTest {

    private StageStateMachine sm;
    private InMemoryStageTransitionRepository repo;
    private TrailerProject project;

    @BeforeEach
    void setUp() {
        repo = new InMemoryStageTransitionRepository();
        RoleMatrix matrix = new RoleMatrix();
        List<StageHandler> handlers = List.of(
                new StageA1Handler(), new StageA2Handler(),
                new StageA3Handler(),
                new StageA4Handler(
                        new com.trailer.core.policy.DefaultQualityGatePolicy(
                                new com.trailer.core.policy.DefaultMetricResolver()),
                        List.of()),
                new StageA5Handler(new com.trailer.core.policy.DefaultEmbargoPolicy())
        );
        sm = new StageStateMachine(handlers, repo, matrix);
        project = new TrailerProject("T", TrailerType.GAMEPLAY,
                LocalDate.now().plusDays(10));
    }

    @Test
    void invalidSequenceRejected() {
        PolicyResult r = sm.transition(project, StageCode.A3,
                "u1", "PRODUCER", "");
        assertFalse(r.allowed());
        assertTrue(r.reasons().stream().anyMatch(x -> x.contains("Invalid transition")));
        assertEquals(StageCode.A1, project.getCurrentStage());
    }

    @Test
    void wrongRoleRejected() {
        PolicyResult r = sm.transition(project, StageCode.A2,
                "u1", "EDITOR", "");
        assertFalse(r.allowed());
        assertTrue(r.reasons().stream().anyMatch(x -> x.contains("not allowed")));
    }

    @Test
    void exitCriteriaFailureRejected() {
        // A1->A2 при пустом проекте: Brief is missing
        PolicyResult r = sm.transition(project, StageCode.A2,
                "u1", "PRODUCER", "");
        assertFalse(r.allowed());
        assertTrue(r.reasons().stream().anyMatch(x -> x.contains("Brief")));
        assertEquals(StageCode.A1, project.getCurrentStage());
    }

    @Test
    void successfulTransitionRecorded() {
        // Наполняем проект под A1
        Brief brief = new Brief(project.getId(), "goal", "aud",
                List.of("m"), 30.0, "tone", List.of());
        brief.approve("producer");
        project.attachBrief(brief);
        Scenario sc = new Scenario(project.getId(), "1.0");
        sc.addScene(new Scene(sc.getId(), 1, 10.0,
                List.of("a1"), "desc"));
        project.addScenario(sc);
        project.addPlatformTarget("youtube");

        PolicyResult r = sm.transition(project, StageCode.A2,
                "prod-1", "PRODUCER", "ok");
        assertTrue(r.allowed(), r.reasons().toString());
        assertEquals(StageCode.A2, project.getCurrentStage());
        assertEquals(ProjectStatus.IN_PROGRESS, project.getStatus());
        assertEquals(1, sm.history(project.getId()).size());
        assertEquals("APPROVE", sm.history(project.getId()).get(0).getDecision());
    }

    @Test
    void idempotentRepeatDoesNotDuplicate() {
        Brief brief = new Brief(project.getId(), "goal", "aud",
                List.of("m"), 30.0, "tone", List.of());
        brief.approve("producer");
        project.attachBrief(brief);
        Scenario sc = new Scenario(project.getId(), "1.0");
        sc.addScene(new Scene(sc.getId(), 1, 10.0, List.of("a1"), "desc"));
        project.addScenario(sc);
        project.addPlatformTarget("youtube");

        PolicyResult r1 = sm.transition(project, StageCode.A2,
                "prod-1", "PRODUCER", "ok");
        assertTrue(r1.allowed());

        PolicyResult r2 = sm.transition(project, StageCode.A2,
                "prod-1", "PRODUCER", "ok");
        assertTrue(r2.allowed());
        assertEquals(1, sm.history(project.getId()).size());
    }

    @Test
    void explicitRejectRecorded() {
        PolicyResult r = sm.rejectTransition(project, StageCode.A2,
                "prod-1", "PRODUCER", "not ready");
        assertFalse(r.allowed());
        assertEquals(1, sm.history(project.getId()).size());
        assertEquals("REJECT", sm.history(project.getId()).get(0).getDecision());
        assertEquals(StageCode.A1, project.getCurrentStage());
    }

    @Test
    void duplicateHandlerThrows() {
        List<StageHandler> handlers = List.of(
                new StageA1Handler(), new StageA1Handler());
        assertThrows(IllegalStateException.class,
                () -> new StageStateMachine(handlers, repo, new RoleMatrix()));
    }

    @Test
    void nullArgumentsThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> sm.transition(null, StageCode.A2, "u", "R", ""));
        assertThrows(IllegalArgumentException.class,
                () -> sm.transition(project, null, "u", "R", ""));
        assertThrows(IllegalArgumentException.class,
                () -> sm.transition(project, StageCode.A2, "", "R", ""));
    }
}