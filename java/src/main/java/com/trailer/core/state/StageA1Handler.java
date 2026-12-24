package com.trailer.core.state;

import com.trailer.core.domain.*;

import java.util.ArrayList;
import java.util.List;

public class StageA1Handler implements StageHandler {

    @Override
    public StageCode supportedStage() {
        return StageCode.A1;
    }

    @Override
    public List<String> entryCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();

        // На входе A1 проект ещё только создан; обязателен только заголовок и дедлайн
        if (project.getTitle() == null || project.getTitle().isBlank()) {
            errors.add("Project title is required");
        }
        if (project.getDeadline() == null) {
            errors.add("Project deadline is required");
        }
        return errors;
    }

    @Override
    public List<String> exitCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();

        // 1. Бриф должен существовать и быть утверждён
        Brief brief = project.getBrief();
        if (brief == null) {
            errors.add("Brief is missing");
        } else {
            if (brief.getApprovedBy() == null || brief.getApprovedBy().isBlank()) {
                errors.add("Brief is not approved");
            }
            if (brief.getApprovedAt() == null) {
                errors.add("Brief approval timestamp is missing");
            }
            if (brief.getGoal() == null || brief.getGoal().isBlank()) {
                errors.add("Brief goal is empty");
            }
            if (brief.getKeyMessages() == null || brief.getKeyMessages().isEmpty()) {
                errors.add("Brief key messages are empty");
            }
            if (brief.getDurationTarget() <= 0) {
                errors.add("Brief duration target must be positive");
            }
        }

        // 2. Сценарий должен существовать и содержать хотя бы одну сцену
        if (project.getScenarios().isEmpty()) {
            errors.add("Scenario is missing");
        } else {
            Scenario scenario = project.getScenarios().get(project.getScenarios().size() - 1);
            if (scenario.getScenes() == null || scenario.getScenes().isEmpty()) {
                errors.add("Scenario has no scenes");
            } else {
                // Сцены должны иметь положительную длительность и описание
                for (Scene s : scenario.getScenes()) {
                    if (s.getDurationSec() <= 0) {
                        errors.add("Scene " + s.getId() + " has non-positive duration");
                    }
                    if (s.getRequiredAssets() == null || s.getRequiredAssets().isEmpty()) {
                        errors.add("Scene " + s.getId() + " has no required assets");
                    }
                }
            }
        }

        // 3. Целевые платформы должны быть заданы
        if (project.getPlatformTargets().isEmpty()) {
            errors.add("Platform targets are required");
        }

        // 4. Если ассеты уже приложены к A1 — они не должны быть под блокирующим эмбарго
        //    (полная проверка эмбарго выполняется политикой EmbargoPolicy на A5,
        //     но на A1 мы фиксируем, что не тащим в проект заведомо недоступное)
        project.getPackages().stream()
                .flatMap(p -> p.getAssets().stream())
                .filter(a -> a.getEmbargoUntil() != null
                        && a.getEmbargoUntil().isAfter(java.time.Instant.now()))
                .forEach(a -> errors.add(
                        "Asset " + a.getId() + " is under embargo until "
                                + a.getEmbargoUntil()));

        return errors;
    }
}