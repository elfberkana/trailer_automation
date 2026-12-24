package com.trailer.core.policy;

import com.trailer.core.domain.QualityCriterion;
import com.trailer.core.domain.StageCode;
import com.trailer.core.domain.TrailerVersion;

import java.util.List;

public interface QualityGatePolicy {
    GateResult evaluate(TrailerVersion version, List<QualityCriterion> criteria, StageCode stage);
}