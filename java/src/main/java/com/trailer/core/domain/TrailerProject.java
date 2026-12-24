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
    private final Set<String> platformTargets = new LinkedHashSet<>();
    private Brief brief;
    private final List<AssetPackage> packages = new ArrayList<>();
    private final List<Scenario> scenarios = new ArrayList<>();
    private final List<TrailerVersion> versions = new ArrayList<>();
    private final List<DeliveryPackage> deliveries = new ArrayList<>();
    private final List<ContentRestriction> restrictions = new ArrayList<>();

    public TrailerProject(String title, TrailerType type, LocalDate deadline) {
        super(null);
        this.title = title;
        this.type = type;
        this.deadline = deadline;
        this.status = ProjectStatus.DRAFT;
        this.currentStage = StageCode.A1;
    }

    public void attachBrief(Brief brief) {
        if (brief == null) throw new IllegalArgumentException("Brief required");
        if (!brief.getProjectId().equals(this.id))
            throw new IllegalStateException("Brief belongs to another project");
        this.brief = brief;
    }

    public void advanceTo(StageCode next) {
        if (next.ordinal() != currentStage.ordinal() + 1)
            throw new IllegalStateException(
                    "Cannot jump from " + currentStage + " to " + next);
        this.currentStage = next;
    }

    public String getTitle() { return title; }
    public TrailerType getType() { return type; }
    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus s) { this.status = s; }
    public StageCode getCurrentStage() { return currentStage; }
    public LocalDate getDeadline() { return deadline; }
    public Brief getBrief() { return brief; }

    public Set<String> getPlatformTargets() {
        return Collections.unmodifiableSet(platformTargets);
    }
    public void addPlatformTarget(String p) { platformTargets.add(p); }

    public List<AssetPackage> getPackages() {
        return Collections.unmodifiableList(packages);
    }
    public void addPackage(AssetPackage p) { packages.add(p); }

    public List<Scenario> getScenarios() {
        return Collections.unmodifiableList(scenarios);
    }
    public void addScenario(Scenario s) { scenarios.add(s); }

    public List<TrailerVersion> getVersions() {
        return Collections.unmodifiableList(versions);
    }
    public void addVersion(TrailerVersion v) { versions.add(v); }

    public List<DeliveryPackage> getDeliveries() {
        return Collections.unmodifiableList(deliveries);
    }
    public void addDelivery(DeliveryPackage d) { deliveries.add(d); }

    public List<ContentRestriction> getRestrictions() {
        return Collections.unmodifiableList(restrictions);
    }
    public void addRestriction(ContentRestriction r) { restrictions.add(r); }
}