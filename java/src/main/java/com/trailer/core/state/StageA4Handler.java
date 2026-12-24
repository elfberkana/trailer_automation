package com.trailer.core.state;

import com.trailer.core.domain.*;
//import com.trailer.core.policy.DefaultQualityGatePolicy;
import com.trailer.core.policy.GateResult;
import com.trailer.core.policy.QualityGatePolicy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StageA4Handler implements StageHandler {

    private final QualityGatePolicy qualityPolicy;
    private final List<QualityCriterion> criteria;

    public StageA4Handler(QualityGatePolicy qualityPolicy,
                          List<QualityCriterion> criteria) {
        this.qualityPolicy = qualityPolicy;
        this.criteria = criteria;
    }

    @Override
    public StageCode supportedStage() {
        return StageCode.A4;
    }

    @Override
    public List<String> entryCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();
        boolean hasDraft = project.getVersions().stream()
                .anyMatch(v -> "DRAFT".equals(v.getKind()));
        if (!hasDraft) {
            errors.add("Draft version is required before A4");
        }
        return errors;
    }

    @Override
    public List<String> exitCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();

        // 1. Должна существовать финальная версия
        Optional<TrailerVersion> finalVersion = project.getVersions().stream()
                .filter(v -> "FINAL".equals(v.getKind()))
                .reduce((first, second) -> second); // берём последнюю

        if (finalVersion.isEmpty()) {
            errors.add("Final version is required");
            return errors;
        }

        TrailerVersion v = finalVersion.get();

        // 2. Финальная версия должна быть утверждена
        if (v.getApprovedAt() == null) {
            errors.add("Final version is not approved");
        }

        // 3. Quality gate этапа A4
        GateResult gate = qualityPolicy.evaluate(v, criteria, StageCode.A4);
        if (!gate.passed()) {
            errors.add("Quality gate A4 failed: score=" + gate.weightedScore());
            gate.results().stream()
                    .filter(r -> !r.isPassed())
                    .forEach(r -> errors.add("Criterion failed: " + r.getCriterionId()));
        }

        // 4. Спецификации финальной версии должны быть заполнены
        if (v.getSpecs() == null || v.getSpecs().isEmpty()) {
            errors.add("Final version specs are empty");
        } else {
            for (String key : List.of("width", "height", "fps", "codec",
                    "bitrate", "duration", "file_size")) {
                if (!v.getSpecs().containsKey(key)) {
                    errors.add("Final version spec missing: " + key);
                }
            }
        }

        return errors;
    }
}