package com.trailer.core.domain;

import java.time.Instant;
import java.util.Map;

public class VfxAsset extends Asset {
    private final String renderProfile;
    public VfxAsset(String packageId, String uri, Map<String,Object> md,
                    Instant embargo, String license, String renderProfile) {
        super(packageId, AssetType.VFX, uri, md, embargo, license);
        this.renderProfile = renderProfile;
    }
    @Override
    public boolean isReadyForUse(Instant now) {
        return (embargoUntil == null || !embargoUntil.isAfter(now))
                && "valid".equals(licenseStatus) && renderProfile != null;
    }
}