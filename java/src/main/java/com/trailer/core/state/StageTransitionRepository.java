package com.trailer.core.state;

import java.util.List;

public interface StageTransitionRepository {

    void save(StageTransition transition);

    /** Найти существующий переход по ключу идемпотентности (для повторных вызовов). */
    StageTransition findByIdempotencyKey(String key);

    /** История переходов проекта — для аудита и отчёта о работах. */
    List<StageTransition> findByProject(String projectId);

    /** Последний успешный переход проекта (decision = APPROVE). */
    StageTransition findLastApproved(String projectId);
}