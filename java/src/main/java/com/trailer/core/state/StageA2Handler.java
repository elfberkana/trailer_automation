package com.trailer.core.state;

import com.trailer.core.domain.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class StageA2Handler implements StageHandler {

    @Override
    public StageCode supportedStage() {
        return StageCode.A2;
    }

    @Override
    public List<String> entryCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();
        if (project.getScenarios().isEmpty()) {
            errors.add("Scenario is required before A2");
        }
        //if (project.getPackages().isEmpty()) {
        //    errors.add("Asset package is required before A2");
        //}
        return errors;
    }

    @Override
    public List<String> exitCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();
        Instant now = Instant.now();

        // 1. Должен быть хотя бы один сценарий с непустым списком сцен
        if (project.getScenarios().isEmpty()) {
            errors.add("No scenario attached");
        } else {
            boolean hasScenes = project.getScenarios().stream()
                    .anyMatch(s -> s.getScenes() != null && !s.getScenes().isEmpty());
            if (!hasScenes) {
                errors.add("Scenario has no scenes");
            }
        }

        // 2. Пакеты ассетов: все ассеты должны быть готовы к использованию
        List<Asset> allAssets = project.getPackages().stream()
                .flatMap(p -> p.getAssets().stream())
                .collect(Collectors.toList());

        if (allAssets.isEmpty()) {
            errors.add("No assets in packages");
        }

        List<String> notReady = allAssets.stream()
                .filter(a -> !a.isReadyForUse(now))
                .map(Entity::getId)
                .collect(Collectors.toList());
        if (!notReady.isEmpty()) {
            errors.add("Assets not ready: " + notReady);
        }

        // 3. Обязательные типы материалов: gameplay и хотя бы один из (music|sfx)
        Set<AssetType> types = allAssets.stream()
                .map(Asset::getType)
                .collect(Collectors.toSet());

        if (!types.contains(AssetType.GAMEPLAY)) {
            errors.add("Gameplay material is required");
        }
        boolean hasAudio = types.contains(AssetType.MUSIC) || types.contains(AssetType.SFX);
        if (!hasAudio) {
            errors.add("Music or SFX material is required");
        }

        return errors;
    }
}