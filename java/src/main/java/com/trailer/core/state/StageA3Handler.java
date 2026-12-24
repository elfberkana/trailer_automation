package com.trailer.core.state;

import com.trailer.core.domain.*;

import java.util.*;
import java.util.stream.Collectors;

public class StageA3Handler implements StageHandler {

    @Override
    public StageCode supportedStage() {
        return StageCode.A3;
    }

    @Override
    public List<String> entryCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();

        // На входе A3 должны быть материалы из A2
        List<Asset> allAssets = project.getPackages().stream()
                .flatMap(p -> p.getAssets().stream())
                .collect(Collectors.toList());
        if (allAssets.isEmpty()) {
            errors.add("No materials from A2");
        } else {
            Set<AssetType> types = allAssets.stream()
                    .map(Asset::getType)
                    .collect(Collectors.toSet());
            if (!types.contains(AssetType.GAMEPLAY)) {
                errors.add("Gameplay material is required before A3");
            }
            if (!types.contains(AssetType.MUSIC) && !types.contains(AssetType.SFX)) {
                errors.add("Music or SFX material is required before A3");
            }
        }

        // Сценарий должен существовать
        if (project.getScenarios().isEmpty()) {
            errors.add("Scenario is required before A3");
        }
        return errors;
    }

    @Override
    public List<String> exitCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();

        // 1. Должен существовать черновик (TrailerVersion с kind = DRAFT)
        Optional<TrailerVersion> draftOpt = project.getVersions().stream()
                .filter(v -> "DRAFT".equals(v.getKind()))
                .reduce((first, second) -> second); // последний черновик
        if (draftOpt.isEmpty()) {
            errors.add("Draft version is missing");
            return errors;
        }
        TrailerVersion draft = draftOpt.get();

        // 2. Покрытие сцен: все required_assets должны присутствовать в черновике
        Scenario scenario = project.getScenarios()
                .get(project.getScenarios().size() - 1);
        List<Scene> scenes = scenario.getScenes();
        if (scenes == null || scenes.isEmpty()) {
            errors.add("Scenario has no scenes");
            return errors;
        }

        Set<String> draftAssetIds = new HashSet<>(draft.getAssetIds());
        int covered = 0;
        List<String> missingByScene = new ArrayList<>();

        for (Scene s : scenes) {
            Set<String> required = new HashSet<>(s.getRequiredAssets());
            Set<String> missing = new HashSet<>(required);
            missing.removeAll(draftAssetIds);

            if (missing.isEmpty()) {
                covered++;
                s.setStatus("covered");
            } else {
                s.setStatus("incomplete");
                missingByScene.add("Scene " + s.getId() + " missing: " + missing);
            }
        }

        if (!missingByScene.isEmpty()) {
            errors.addAll(missingByScene);
        }

        double coverage = scenes.isEmpty() ? 0.0
                : (double) covered / scenes.size() * 100.0;
        if (coverage < 100.0) {
            errors.add(String.format("Draft coverage is %.2f%% (required 100%%)",
                    coverage));
        }

        // 3. Черновик должен иметь базовые технические спецификации
        Map<String, Object> specs = draft.getSpecs();
        if (specs == null || specs.isEmpty()) {
            errors.add("Draft specs are empty");
        } else {
            for (String key : List.of("duration")) {
                if (!specs.containsKey(key)) {
                    errors.add("Draft spec missing: " + key);
                }
            }
        }

        return errors;
    }
}