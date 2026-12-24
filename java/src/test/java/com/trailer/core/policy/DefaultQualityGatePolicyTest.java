package com.trailer.core.policy;

import com.trailer.core.domain.*;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DefaultQualityGatePolicyTest {

    private final DefaultQualityGatePolicy policy =
            new DefaultQualityGatePolicy(new DefaultMetricResolver());

    private TrailerVersion version(double duration, int bitrate) {
        Map<String, Object> s = new HashMap<>();
        s.put("duration", duration);
        s.put("bitrate", bitrate);
        s.put("width", 1920);
        s.put("height", 1080);
        return new TrailerVersion("p1", "FINAL", "uri", s);
    }

    @Test
    void allMandatoryPassed() {
        List<QualityCriterion> criteria = List.of(
                new QualityCriterion(StageCode.A4, "dur", "duration", 60.0, 1.0, true),
                new QualityCriterion(StageCode.A4, "br", "bitrate", 6000.0, 0.5, true)
        );
        GateResult r = policy.evaluate(version(50.0, 8000), criteria, StageCode.A4);
        assertTrue(r.passed());
        assertEquals(1.0, r.weightedScore());
        assertEquals(2, r.results().size());
    }

    @Test
    void mandatoryFailedBlocks() {
        List<QualityCriterion> criteria = List.of(
                new QualityCriterion(StageCode.A4, "dur", "duration", 60.0, 1.0, true)
        );
        GateResult r = policy.evaluate(version(999.0, 8000), criteria, StageCode.A4);
        assertFalse(r.passed());
    }

    @Test
    void optionalFailedDoesNotBlockButLowersScore() {
        List<QualityCriterion> criteria = List.of(
                new QualityCriterion(StageCode.A4, "dur", "duration", 60.0, 1.0, true),
                new QualityCriterion(StageCode.A4, "br", "bitrate", 99999.0, 1.0, false)
        );
        GateResult r = policy.evaluate(version(50.0, 8000), criteria, StageCode.A4);
        assertTrue(r.passed());
        assertEquals(0.5, r.weightedScore());
    }

    @Test
    void criteriaOfOtherStageAreIgnored() {
        List<QualityCriterion> criteria = List.of(
                new QualityCriterion(StageCode.A1, "dur", "duration", 60.0, 1.0, true)
        );
        GateResult r = policy.evaluate(version(999.0, 8000), criteria, StageCode.A4);
        assertTrue(r.passed());
        assertTrue(r.results().isEmpty());
    }

    @Test
    void unknownMetricThrows() {
        List<QualityCriterion> criteria = List.of(
                new QualityCriterion(StageCode.A4, "x", "unknown", 1.0, 1.0, true)
        );
        assertThrows(IllegalArgumentException.class,
                () -> policy.evaluate(version(50.0, 8000), criteria, StageCode.A4));
    }
}