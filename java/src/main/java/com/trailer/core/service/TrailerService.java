// Сервис оркестрации

package com.trailer.core.service;

import com.trailer.core.domain.*;
import com.trailer.core.policy.*;
import com.trailer.core.state.StageStateMachine;
import com.trailer.core.state.StageTransition;

import java.util.*;

public class TrailerService {
    private final StageStateMachine stateMachine;
    private final EmbargoPolicy embargoPolicy;
    private final PlatformSpecPolicy specPolicy;
    private final QualityGatePolicy qualityPolicy;

    public TrailerService(StageStateMachine sm,
                          EmbargoPolicy e,
                          PlatformSpecPolicy s,
                          QualityGatePolicy q) {
        this.stateMachine = sm;
        this.embargoPolicy = e;
        this.specPolicy = s;
        this.qualityPolicy = q;
    }

    public PolicyResult checkEmbargo(List<String> assetIds,
                                     Map<String, Asset> assets,
                                     Map<String, List<ContentRestriction>> restrictions,
                                     String platform) {
        return embargoPolicy.apply(
                new EmbargoContext(assetIds, assets, restrictions, platform, null));
    }

    public List<DeliveryPackage> buildDelivery(TrailerVersion v,
                                               Map<String, PlatformSpec> specs,
                                               List<String> files) {
        List<DeliveryPackage> out = new ArrayList<>();
        for (Map.Entry<String, PlatformSpec> e : specs.entrySet()) {
            PolicyResult r = specPolicy.validate(v, e.getValue());
            out.add(new DeliveryPackage(
                    UUID.randomUUID().toString(),
                    v.getProjectId(), v.getId(), e.getKey(),
                    r.allowed(), files, r.reasons()));
        }
        return out;
    }

    public GateResult runQualityGate(TrailerVersion v,
                                     List<QualityCriterion> criteria,
                                     StageCode stage) {
        return qualityPolicy.evaluate(v, criteria, stage);
    }

    public PolicyResult tryTransition(TrailerProject p, StageCode to,
                                      String actorId, String actorRole, String comment) {
        return stateMachine.transition(p, to, actorId, actorRole, comment);
    }

    public List<StageTransition> transitionHistory(String projectId) {
        return stateMachine.history(projectId);
    }
}