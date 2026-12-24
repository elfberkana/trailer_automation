package com.trailer.core.domain;

import java.time.Instant;
import java.util.Map;

public class MusicAsset extends Asset {
    private final int sampleRate;

    public MusicAsset(String packageId, String uri, Map<String, Object> metadata,
                      Instant embargoUntil, String licenseStatus, int sampleRate) {
        super(packageId, AssetType.MUSIC, uri, metadata, embargoUntil, licenseStatus);
        this.sampleRate = sampleRate;
    }

    public int getSampleRate() { return sampleRate; }

    @Override
    public boolean isReadyForUse(Instant now) {
        return (embargoUntil == null || !embargoUntil.isAfter(now))
                && "valid".equals(licenseStatus) && sampleRate > 0;
    }
}