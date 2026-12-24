package com.trailer.core.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AssetPackage extends Entity {
    private final String projectId;
    private String version;
    private double completenessScore;
    private String status;
    private final List<Asset> assets = new ArrayList<>();

    public AssetPackage(String projectId, String version) {
        super(null);
        this.projectId = projectId;
        this.version = version;
        this.status = "DRAFT";
    }

    public String getProjectId() { return projectId; }
    public String getVersion() { return version; }
    public double getCompletenessScore() { return completenessScore; }
    public String getStatus() { return status; }

    public void setCompletenessScore(double v) { this.completenessScore = v; }
    public void setStatus(String s) { this.status = s; }

    public List<Asset> getAssets() { return Collections.unmodifiableList(assets); }
    public void addAsset(Asset a) { assets.add(a); }
}