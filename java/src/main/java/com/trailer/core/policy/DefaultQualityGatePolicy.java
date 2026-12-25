// Реализация политики, алгоритм 6: оценка качества на контрольных точках

package com.trailer.core.policy;

import com.trailer.core.domain.*;
import java.util.*;

public class DefaultQualityGatePolicy implements QualityGatePolicy {
    private final MetricResolver resolver;

    public DefaultQualityGatePolicy(MetricResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public GateResult evaluate(TrailerVersion version,
                               List<QualityCriterion> criteria,
                               StageCode stage) {
        List<QualityCheckResult> results = new ArrayList<>();
        double weighted = 0, totalW = 0;
        boolean mandatoryFailed = false;

        for (QualityCriterion c : criteria) {
            if (c.getStageCode() != stage) continue;   // ключевая строка
            double value = resolver.resolve(c.getMetric(), version);
            boolean passed = value >= c.getThreshold();
            results.add(new QualityCheckResult(
                    version.getId(), c.getId(), value, passed));

            if (c.isMandatory() && !passed) mandatoryFailed = true;
            if (c.getWeight() > 0) {
                weighted += c.getWeight() * (passed ? 1.0 : 0.0);
                totalW += c.getWeight();
            }
        }
        double score = totalW > 0 ? weighted / totalW : 0;

        return new GateResult(!mandatoryFailed,
                Math.round(score * 10000.0) / 10000.0, results);
    }
}