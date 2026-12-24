package com.trailer.core.domain;

import java.time.Instant;
import java.util.Map;

public class GameplayAsset extends Asset {
    private final String buildVersion;
    public GameplayAsset(String packageId, String uri, Map<String,Object> md,
                         Instant embargo, String license, String buildVersion) {
        super(packageId, AssetType.GAMEPLAY, uri, md, embargo, license);
        this.buildVersion = buildVersion;
    }
    @Override
    public boolean isReadyForUse(Instant now) {
        return (embargoUntil == null || !embargoUntil.isAfter(now))
                && "valid".equals(licenseStatus) && buildVersion != null;
    }
}