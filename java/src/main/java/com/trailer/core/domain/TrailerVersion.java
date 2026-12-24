// Версия трейлера

package com.trailer.core.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

public class TrailerVersion extends Entity {
    private final String projectId;
    private final String kind;           // DRAFT | FINAL
    private final String uri;
    private final Map<String, Object> specs; // width,height,fps,codec,bitrate,duration,file_size
    private final List<String> assetIds = new ArrayList<>();
    private Instant approvedAt;

    public TrailerVersion(String projectId, String kind, String uri, Map<String, Object> specs) {
        super(null);
        this.projectId = projectId;
        this.kind = kind;
        this.uri = uri;
        this.specs = new HashMap<>(specs);
    }

    public String getProjectId() { return projectId; }
    public String getKind() { return kind; }
    public String getUri() { return uri; }
    public Map<String, Object> getSpecs() {
        return Collections.unmodifiableMap(specs);
    }
    public Instant getApprovedAt() { return approvedAt; }
    public List<String> getAssetIds() {
        return Collections.unmodifiableList(assetIds);
    }

    public void setAssetIds(List<String> ids) {
        this.assetIds.clear();
        if (ids != null) this.assetIds.addAll(ids);
    }

    public boolean isFinal() { return "FINAL".equals(kind); }

    public void approve() {
        this.approvedAt = Instant.now();
    }
}