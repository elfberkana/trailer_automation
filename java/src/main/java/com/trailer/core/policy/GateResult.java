package com.trailer.core.policy;

import com.trailer.core.domain.QualityCheckResult;
import java.util.List;

public record GateResult(boolean passed, double weightedScore, List<QualityCheckResult> results) {}