// Реализация политики, алгоритм 2: проверка ограничений на показ контента

package com.trailer.core.policy;

import com.trailer.core.domain.*;
import java.time.Instant;
import java.util.*;

public class DefaultEmbargoPolicy implements EmbargoPolicy {
    @Override
    public PolicyResult apply(EmbargoContext ctx) {
        List<String> blocking = new ArrayList<>();
        Instant date = ctx.date() != null ? ctx.date() : Instant.now();

        for (String aid : ctx.assetIds()) {
            Asset asset = ctx.assetsById().get(aid);
            if (asset == null) continue;

            if (asset.getEmbargoUntil() != null && asset.getEmbargoUntil().isAfter(date)) {
                blocking.add(aid);
                continue;
            }
            for (ContentRestriction r : ctx.restrictionsByAsset().getOrDefault(aid, List.of())) {
                if (r.isBlocking() && r.isActiveFor(ctx.platform(), date)) {
                    blocking.add(aid);
                    break;
                }
            }
        }
        return blocking.isEmpty()
                ? PolicyResult.ok()
                : PolicyResult.blocked(blocking);
    }
}