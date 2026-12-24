package com.trailer.core.domain;

import java.time.Instant;
import java.util.Map;

public class SfxAsset extends Asset {
    private final int sampleRate;
    public SfxAsset(String packageId, String uri, Map<String,Object> md,
                    Instant embargo, String license, int sampleRate) {
        super(packageId, AssetType.SFX, uri, md, embargo, license);
        this.sampleRate = sampleRate;
    }
    @Override
    public boolean isReadyForUse(Instant now) {
        return (embargoUntil == null || !embargoUntil.isAfter(now))
                && "valid".equals(licenseStatus) && sampleRate > 0;
    }
}