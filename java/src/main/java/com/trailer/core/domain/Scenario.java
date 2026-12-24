package com.trailer.core.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Scenario extends Entity {
    private final String projectId;
    private String version;
    private String status;
    private final List<Scene> scenes = new ArrayList<>();

    public Scenario(String projectId, String version) {
        super(null);
        this.projectId = projectId;
        this.version = version;
        this.status = "DRAFT";
    }

    public String getProjectId() { return projectId; }
    public String getVersion() { return version; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }

    public List<Scene> getScenes() { return Collections.unmodifiableList(scenes); }
    public void addScene(Scene s) { scenes.add(s); }
}