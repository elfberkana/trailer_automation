package com.trailer.core.domain;

public class MusicAsset extends Asset {
    private final int sampleRate;
    public MusicAsset(String packageId, String uri, Map<String,Object> md,
                    Instant embargo, String license, int sampleRate) {
        super(packageId, AssetType.MUSIC, uri, md, embargo, license);
        this.sampleRate = sampleRate;
    }
    @Override
    public boolean isReadyForUse(Instant now) {
        return (embargoUntil == null || !embargoUntil.isAfter(now))
                && "valid".equals(licenseStatus) && sampleRate > 0;
    }
}