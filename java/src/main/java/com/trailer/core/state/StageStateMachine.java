package com.trailer.core.state;

import com.trailer.core.domain.ProjectStatus;
import com.trailer.core.domain.StageCode;
import com.trailer.core.domain.TrailerProject;
import com.trailer.core.policy.PolicyResult;

import java.util.*;

public class StageStateMachine {

    private final Map<StageCode, StageHandler> handlers = new EnumMap<>(StageCode.class);
    private final StageTransitionRepository transitionRepository;
    private final RoleMatrix roleMatrix;

    public StageStateMachine(List<StageHandler> handlerList,
                             StageTransitionRepository transitionRepository,
                             RoleMatrix roleMatrix) {
        if (handlerList == null) throw new IllegalArgumentException("handlers required");
        if (transitionRepository == null)
            throw new IllegalArgumentException("transitionRepository required");
        if (roleMatrix == null) throw new IllegalArgumentException("roleMatrix required");

        for (StageHandler h : handlerList) {
            StageHandler prev = handlers.put(h.supportedStage(), h);
            if (prev != null) {
                throw new IllegalStateException(
                        "Duplicate handler for stage " + h.supportedStage());
            }
        }
        this.transitionRepository = transitionRepository;
        this.roleMatrix = roleMatrix;
    }

    /**
     * Попытка перехода проекта на следующий этап.
     *
     * @param project  проект (мутируется при успехе)
     * @param toStage  целевой этап; должен быть ровно на 1 больше текущего
     * @param actorId  идентификатор инициатора (для аудита)
     * @param actorRole роль инициатора (проверяется по RoleMatrix)
     * @param comment  комментарий (необязательно)
     * @return PolicyResult: allowed=true — переход выполнен; иначе reasons — причины отказа
     */
    public PolicyResult transition(TrailerProject project,
                                   StageCode toStage,
                                   String actorId,
                                   String actorRole,
                                   String comment) {
        if (project == null) throw new IllegalArgumentException("project required");
        if (toStage == null) throw new IllegalArgumentException("toStage required");
        if (actorId == null || actorId.isBlank())
            throw new IllegalArgumentException("actorId required");
        // Если проект уже на целевом этапе — идемпотентный no-op
        if (project.getCurrentStage() == toStage) {
            return PolicyResult.ok();
        }

        StageCode from = project.getCurrentStage();

        // 1. Идемпотентность: если такой APPROVE уже был — вернуть ok без повторной записи
        String idempotencyKey = project.getId() + "|" + from + "|" + toStage
                + "|" + actorId + "|APPROVE";
        StageTransition existing =
                transitionRepository.findByIdempotencyKey(idempotencyKey);
        if (existing != null) {
            // Уже применяли — состояние проекта уже должно быть на toStage
            if (project.getCurrentStage() == toStage) {
                return PolicyResult.ok();
            }
            // Иначе — рассинхрон; сообщаем отказом
            return PolicyResult.blocked(
                    "Idempotent transition exists, but project is on "
                            + project.getCurrentStage());
        }

        // 2. Проверка последовательности этапов: только +1
        if (toStage.ordinal() != from.ordinal() + 1) {
            return reject(project, from, toStage, actorId, actorRole, comment,
                    "Invalid transition: " + from + " -> " + toStage);
        }

        // 3. Проверка роли
        if (!roleMatrix.isAllowed(toStage, actorRole)) {
            return reject(project, from, toStage, actorId, actorRole, comment,
                    "Role " + actorRole + " not allowed to transition to " + toStage);
        }

        // 4. Проверка exitCriteria текущего этапа
        StageHandler currentHandler = handlers.get(from);
        if (currentHandler == null) {
            return reject(project, from, toStage, actorId, actorRole, comment,
                    "No handler registered for current stage " + from);
        }

        List<String> exitErrors;
        try {
            exitErrors = currentHandler.exitCriteria(project);
        } catch (RuntimeException e) {
            // Ошибка внутри критерия — трактуем как отказ, не роняем сервис
            return reject(project, from, toStage, actorId, actorRole, comment,
                    "Exit criteria evaluation failed: " + e.getMessage());
        }

        if (exitErrors != null && !exitErrors.isEmpty()) {
            return reject(project, from, toStage, actorId, actorRole, comment,
                    exitErrors);
        }

        // 5. Проверка entryCriteria целевого этапа (дополнительный барьер)
        StageHandler nextHandler = handlers.get(toStage);
        if (nextHandler != null) {
            List<String> entryErrors;
            try {
                entryErrors = nextHandler.entryCriteria(project);
            } catch (RuntimeException e) {
                return reject(project, from, toStage, actorId, actorRole, comment,
                        "Entry criteria evaluation failed: " + e.getMessage());
            }
            if (entryErrors != null && !entryErrors.isEmpty()) {
                return reject(project, from, toStage, actorId, actorRole, comment,
                        entryErrors);
            }
        }

        // 6. Применяем переход
        try {
            project.advanceTo(toStage);
        } catch (IllegalStateException e) {
            return reject(project, from, toStage, actorId, actorRole, comment,
                    e.getMessage());
        }

        // 7. Обновляем статус проекта
        if (toStage == StageCode.A5) {
            project.setStatus(ProjectStatus.ON_REVIEW);
        } else {
            project.setStatus(ProjectStatus.IN_PROGRESS);
        }

        // 8. Записываем StageTransition (аудит)
        StageTransition transition = new StageTransition(
                project.getId(), from, toStage,
                actorId, actorRole, "APPROVE", comment);
        transitionRepository.save(transition);

        return PolicyResult.ok();
    }

    /**
     * Явный отказ инициатора перехода (например, ревью не пройдено).
     * Не меняет состояние проекта, но фиксирует REJECT в истории.
     */
    public PolicyResult rejectTransition(TrailerProject project,
                                         StageCode toStage,
                                         String actorId,
                                         String actorRole,
                                         String comment) {
        if (project == null) throw new IllegalArgumentException("project required");
        if (toStage == null) throw new IllegalArgumentException("toStage required");

        StageCode from = project.getCurrentStage();
        String key = project.getId() + "|" + from + "|" + toStage
                + "|" + actorId + "|REJECT";
        if (transitionRepository.findByIdempotencyKey(key) != null) {
            return PolicyResult.blocked("Rejection already recorded");
        }

        StageTransition transition = new StageTransition(
                project.getId(), from, toStage,
                actorId, actorRole, "REJECT", comment);
        transitionRepository.save(transition);
        return PolicyResult.blocked(
                "Transition rejected: " + from + " -> " + toStage);
    }

    /** История переходов проекта (для отчёта о работах). */
    public List<StageTransition> history(String projectId) {
        return transitionRepository.findByProject(projectId);
    }

    /** Последний успешный переход проекта. */
    public StageTransition lastApproved(String projectId) {
        return transitionRepository.findLastApproved(projectId);
    }

    // --- вспомогательные ---

    private PolicyResult reject(TrailerProject project,
                                StageCode from, StageCode to,
                                String actorId, String actorRole,
                                String comment, String reason) {
        return reject(project, from, to, actorId, actorRole, comment, List.of(reason));
    }

    private PolicyResult reject(TrailerProject project,
                                StageCode from, StageCode to,
                                String actorId, String actorRole,
                                String comment, List<String> reasons) {
        // Фиксируем отказ в истории (для аудита), состояние проекта не меняем
        String key = project.getId() + "|" + from + "|" + to
                + "|" + actorId + "|REJECT";
        if (transitionRepository.findByIdempotencyKey(key) == null) {
            transitionRepository.save(new StageTransition(
                    project.getId(), from, to,
                    actorId, actorRole, "REJECT", comment));
        }
        return PolicyResult.blocked(reasons);
    }
}