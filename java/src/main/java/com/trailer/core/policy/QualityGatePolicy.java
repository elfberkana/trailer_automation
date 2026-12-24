package com.trailer.core.policy;

public interface QualityGatePolicy {
    GateResult evaluate(TrailerVersion version, List<QualityCriterion> criteria, StageCode stage);
}