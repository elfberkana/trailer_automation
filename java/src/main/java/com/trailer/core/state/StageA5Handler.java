package com.trailer.core.state;

import com.trailer.core.domain.*;
import com.trailer.core.policy.EmbargoContext;
import com.trailer.core.policy.EmbargoPolicy;
import com.trailer.core.policy.PolicyResult;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class StageA5Handler implements StageHandler {

    private final EmbargoPolicy embargoPolicy;

    public StageA5Handler(EmbargoPolicy embargoPolicy) {
        this.embargoPolicy = embargoPolicy;
    }

    @Override
    public StageCode supportedStage() {
        return StageCode.A5;
    }

    @Override
    public List<String> entryCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();

        // Финальная версия должна существовать и быть утверждена
        boolean hasApprovedFinal = project.getVersions().stream()
                .anyMatch(v -> "FINAL".equals(v.getKind()) && v.getApprovedAt() != null);
        if (!hasApprovedFinal) {
            errors.add("Approved final version is required before A5");
        }

        // Целевые платформы должны быть заданы
        if (project.getPlatformTargets().isEmpty()) {
            errors.add("Platform targets are required before A5");
        }
        return errors;
    }

    @Override
    public List<String> exitCriteria(TrailerProject project) {
        List<String> errors = new ArrayList<>();

        // 1. Финальная версия
        Optional<TrailerVersion> finalVersion = project.getVersions().stream()
                .filter(v -> "FINAL".equals(v.getKind()))
                .reduce((first, second) -> second);
        if (finalVersion.isEmpty()) {
            errors.add("Final version is missing");
            return errors;
        }
        TrailerVersion v = finalVersion.get();

        // 2. Доставки должны существовать для всех целевых платформ и быть валидными
        Map<String, List<DeliveryPackage>> deliveriesByPlatform =
                project.getDeliveries().stream()
                        .collect(Collectors.groupingBy(DeliveryPackage::getPlatform));

        for (String platform : project.getPlatformTargets()) {
            List<DeliveryPackage> list = deliveriesByPlatform.get(platform);
            if (list == null || list.isEmpty()) {
                errors.add("Delivery package missing for platform: " + platform);
                continue;
            }
            boolean hasValid = list.stream().anyMatch(DeliveryPackage::isSpecValid);
            if (!hasValid) {
                errors.add("No valid delivery package for platform: " + platform);
            }
        }

        // 3. Проверка эмбарго по ассетам, вошедшим в финальную версию
        List<String> assetIds = extractAssetIds(v);
        Map<String, Asset> assetsById = indexAssets(project);
        Map<String, List<ContentRestriction>> restrictionsByAsset =
                indexRestrictions(project);

        for (String platform : project.getPlatformTargets()) {
            EmbargoContext ctx = new EmbargoContext(
                    assetIds, assetsById, restrictionsByAsset, platform, Instant.now());
            PolicyResult embargo = embargoPolicy.apply(ctx);
            if (!embargo.allowed()) {
                errors.add("Embargo blocks platform " + platform
                        + ": " + embargo.reasons());
            }
        }

        // 4. KPI должны быть собраны хотя бы по одной доставке (если публикация состоялась)
        boolean published = project.getStatus() == ProjectStatus.PUBLISHED;
        if (published) {
            boolean hasKpi = project.getDeliveries().stream()
                    .anyMatch(d -> !d.getKpiRecords().isEmpty());
            if (!hasKpi) {
                errors.add("KPI records are required after publication");
            }
        }

        return errors;
    }

    // --- вспомогательные методы ---

    private List<String> extractAssetIds(TrailerVersion v) {
        Object raw = v.getSpecs().get("asset_ids");
        if (raw instanceof List<?> list) {
            return list.stream().map(String::valueOf).collect(Collectors.toList());
        }
        return List.of();
    }

    private Map<String, Asset> indexAssets(TrailerProject project) {
        return project.getPackages().stream()
                .flatMap(p -> p.getAssets().stream())
                .collect(Collectors.toMap(Entity::getId, a -> a, (a, b) -> a));
    }

    private Map<String, List<ContentRestriction>> indexRestrictions(TrailerProject project) {
        return project.getRestrictions().stream()
                .collect(Collectors.groupingBy(ContentRestriction::getAssetId));
    }
}