// In-memory реализация порта
// Заменяется на JPA-репозиторий без изменения StageStateMachine

package com.trailer.core.state;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class InMemoryStageTransitionRepository implements StageTransitionRepository {

    private final Map<String, StageTransition> byId = new ConcurrentHashMap<>();
    private final Map<String, String> idempotencyIndex = new ConcurrentHashMap<>();

    @Override
    public void save(StageTransition t) {
        String key = t.idempotencyKey();
        String existingId = idempotencyIndex.get(key);
        if (existingId != null) {
            // Уже есть — обновляем запись (не дублируем)
            byId.put(existingId, t);
            return;
        }
        byId.put(t.getId(), t);
        idempotencyIndex.put(key, t.getId());
    }

    @Override
    public StageTransition findByIdempotencyKey(String key) {
        String id = idempotencyIndex.get(key);
        return id != null ? byId.get(id) : null;
    }

    @Override
    public List<StageTransition> findByProject(String projectId) {
        return byId.values().stream()
                .filter(t -> t.getProjectId().equals(projectId))
                .sorted(Comparator.comparing(StageTransition::getTimestamp))
                .collect(Collectors.toList());
    }

    @Override
    public StageTransition findLastApproved(String projectId) {
        return byId.values().stream()
                .filter(t -> t.getProjectId().equals(projectId))
                .filter(t -> "APPROVE".equals(t.getDecision()))
                .max(Comparator.comparing(StageTransition::getTimestamp))
                .orElse(null);
    }
}