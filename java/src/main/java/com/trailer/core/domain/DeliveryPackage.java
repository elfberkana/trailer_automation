// Пакет доставки, доменный объект

package com.trailer.core.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DeliveryPackage extends Entity {
    private final String projectId;
    private final String versionId;
    private final String platform;
    private final boolean specValid;
    private final List<String> files;
    private final List<String> errors;
    private final List<KpiRecord> kpiRecords = new ArrayList<>();

    public DeliveryPackage(String id, String projectId, String versionId,
                           String platform, boolean specValid,
                           List<String> files, List<String> errors) {
        super(id);
        this.projectId = projectId;
        this.versionId = versionId;
        this.platform = platform;
        this.specValid = specValid;
        this.files = new ArrayList<>(files);
        this.errors = new ArrayList<>(errors);
    }

    public String getProjectId() { return projectId; }
    public String getVersionId() { return versionId; }
    public String getPlatform() { return platform; }
    public boolean isSpecValid() { return specValid; }
    public List<String> getFiles() { return Collections.unmodifiableList(files); }
    public List<String> getErrors() { return Collections.unmodifiableList(errors); }

    public List<KpiRecord> getKpiRecords() {
        return Collections.unmodifiableList(kpiRecords);
    }
    public void addKpiRecord(KpiRecord r) { kpiRecords.add(r); }
}