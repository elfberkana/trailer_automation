package com.trailer.core.state;

import com.trailer.core.domain.*;
import com.trailer.core.policy.PolicyResult;
import java.util.*;

public class StageStateMachine {
    private final Map<StageCode, StageHandler> handlers = new EnumMap<>(StageCode.class);

    public StageStateMachine(List<StageHandler> handlerList) {
        for (StageHandler h : handlerList) handlers.put(h.supportedStage(), h);
    }

    /**
     * Попытка перехода. Возвращает PolicyResult:
     * allowed=true — переход выполнен, иначе причины отказа.
     */
    public PolicyResult transition(TrailerProject project,
                                   StageCode toStage,
                                   String actorRole,
                                   Set<String> allowedRolesForToStage) {
        StageCode from = project.getCurrentStage();
        if (toStage.ordinal() != from.ordinal() + 1)
            return PolicyResult.blocked("Invalid transition " + from + " -> " + toStage);

        if (!allowedRolesForToStage.contains(actorRole))
            return PolicyResult.blocked("Role " + actorRole + " not allowed for " + toStage);

        StageHandler current = handlers.get(from);
        if (current != null) {
            List<String> failed = current.exitCriteria(project);
            if (!failed.isEmpty())
                return PolicyResult.blocked(failed);
        }
        // Применяем переход
        project.advanceTo(toStage);
        project.setStatus(ProjectStatus.IN_PROGRESS);
        return PolicyResult.ok();
    }
}