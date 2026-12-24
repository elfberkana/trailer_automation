// Сущность брифа

package com.trailer.core.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Brief extends Entity {
    private final String projectId;
    private final String goal;
    private final String targetAudience;
    private final List<String> keyMessages;
    private final double durationTarget;
    private final String tone;
    private final List<String> constraints;
    private String approvedBy;
    private Instant approvedAt;

    public Brief(String projectId, String goal, String targetAudience,
                 List<String> keyMessages, double durationTarget,
                 String tone, List<String> constraints) {
        super(null);
        this.projectId = projectId;
        this.goal = goal;
        this.targetAudience = targetAudience;
        this.keyMessages = new ArrayList<>(keyMessages);
        this.durationTarget = durationTarget;
        this.tone = tone;
        this.constraints = new ArrayList<>(constraints);
    }

    public String getProjectId() { return projectId; }
    public String getGoal() { return goal; }
    public String getTargetAudience() { return targetAudience; }
    public List<String> getKeyMessages() {
        return Collections.unmodifiableList(keyMessages);
    }
    public double getDurationTarget() { return durationTarget; }
    public String getTone() { return tone; }
    public List<String> getConstraints() {
        return Collections.unmodifiableList(constraints);
    }
    public String getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }

    public void approve(String by) {
        if (by == null || by.isBlank())
            throw new IllegalArgumentException("Approver required");
        this.approvedBy = by;
        this.approvedAt = Instant.now();
    }
}