// Агрегат, корень

package com.trailer.core.domain;

import java.time.LocalDate;
import java.util.*;

public class TrailerProject extends Entity {
    private String title;
    private TrailerType type;
    private ProjectStatus status;
    private StageCode currentStage;
    private LocalDate deadline;
    private final Set<String> platformTargets = new HashSet<>();
    private Brief brief;
    private final List<AssetPackage> packages = new ArrayList<>();
    private final List<Scenario> scenarios = new ArrayList<>();
    private final List<TrailerVersion> versions = new ArrayList<>();

    public TrailerProject(String title, TrailerType type, LocalDate deadline) {
        super(null);
        this.title = title;
        this.type = type;
        this.deadline = deadline;
        this.status = ProjectStatus.DRAFT;
        this.currentStage = StageCode.A1;
    }

    // Инварианты
    public void attachBrief(Brief brief) {
        if (brief == null) throw new IllegalArgumentException("Brief required");
        if (!brief.getProjectId().equals(this.id))
            throw new IllegalStateException("Brief belongs to another project");
        this.brief = brief;
    }

    public void advanceTo(StageCode next) {
        // Проверка последовательности A1→A2→...→A5
        if (next.ordinal() != currentStage.ordinal() + 1)
            throw new IllegalStateException(
                    "Cannot jump from " + currentStage + " to " + next);
        this.currentStage = next;
    }

    // Геттеры/мутаторы с проверками
    public Brief getBrief() { return brief; }
    public StageCode getCurrentStage() { return currentStage; }
    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus s) { this.status = s; }
    public List<TrailerVersion> getVersions() { return Collections.unmodifiableList(versions); }
    public void addVersion(TrailerVersion v) { versions.add(v); }
    public List<AssetPackage> getPackages() { return packages; }
    public List<Scenario> getScenarios() { return scenarios; }
    public Set<String> getPlatformTargets() { return platformTargets; }
}