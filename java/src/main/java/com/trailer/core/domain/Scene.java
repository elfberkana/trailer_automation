package com.trailer.core.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Scene extends Entity {
    private final String scenarioId;
    private final int order;
    private final double durationSec;
    private final List<String> requiredAssets;
    private final String description;
    private String status;

    public Scene(String scenarioId, int order, double durationSec,
                 List<String> requiredAssets, String description) {
        super(null);
        this.scenarioId = scenarioId;
        this.order = order;
        this.durationSec = durationSec;
        this.requiredAssets = new ArrayList<>(requiredAssets);
        this.description = description;
        this.status = "pending";
    }

    public String getScenarioId() { return scenarioId; }
    public int getOrder() { return order; }
    public double getDurationSec() { return durationSec; }
    public List<String> getRequiredAssets() {
        return Collections.unmodifiableList(requiredAssets);
    }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
}