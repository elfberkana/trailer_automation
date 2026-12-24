// Базовый класс иерархии

package com.trailer.core.domain;

import java.time.Instant;
import java.util.Map;

public abstract class Asset extends Entity {
    protected final String packageId;
    protected final AssetType type;
    protected final String uri;
    protected final Map<String, Object> metadata;
    protected Instant embargoUntil;
    protected String licenseStatus;

    protected Asset(String packageId, AssetType type, String uri,
                    Map<String, Object> metadata, Instant embargoUntil, String licenseStatus) {
        super(null);
        this.packageId = packageId;
        this.type = type;
        this.uri = uri;
        this.metadata = metadata;
        this.embargoUntil = embargoUntil;
        this.licenseStatus = licenseStatus;
    }

    public abstract boolean isReadyForUse(Instant now); // полиморфная проверка

    public String getPackageId() { return packageId; }
    public AssetType getType() { return type; }
    public String getUri() { return uri; }
    public Instant getEmbargoUntil() { return embargoUntil; }
    public String getLicenseStatus() { return licenseStatus; }
    public java.util.Map<String, Object> getMetadata() {
        return java.util.Collections.unmodifiableMap(metadata);
    }
}