package com.trailer.core.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AssetTest {

    @Test
    void gameplayAssetReadyWhenNoEmbargoAndValidLicense() {
        GameplayAsset a = new GameplayAsset("pkg", "uri", Map.of(),
                null, "valid", "build-1");
        assertTrue(a.isReadyForUse(Instant.now()));
    }

    @Test
    void gameplayAssetNotReadyWhenEmbargoActive() {
        GameplayAsset a = new GameplayAsset("pkg", "uri", Map.of(),
                Instant.now().plusSeconds(3600), "valid", "build-1");
        assertFalse(a.isReadyForUse(Instant.now()));
    }

    @Test
    void gameplayAssetNotReadyWhenLicenseInvalid() {
        GameplayAsset a = new GameplayAsset("pkg", "uri", Map.of(),
                null, "expired", "build-1");
        assertFalse(a.isReadyForUse(Instant.now()));
    }

    @Test
    void gameplayAssetNotReadyWhenBuildMissing() {
        GameplayAsset a = new GameplayAsset("pkg", "uri", Map.of(),
                null, "valid", null);
        assertFalse(a.isReadyForUse(Instant.now()));
    }

    @Test
    void vfxAssetNotReadyWhenRenderProfileMissing() {
        VfxAsset a = new VfxAsset("pkg", "uri", Map.of(),
                null, "valid", null);
        assertFalse(a.isReadyForUse(Instant.now()));
    }

    @Test
    void sfxAssetNotReadyWhenSampleRateZero() {
        SfxAsset a = new SfxAsset("pkg", "uri", Map.of(),
                null, "valid", 0);
        assertFalse(a.isReadyForUse(Instant.now()));
    }

    @Test
    void assetMetadataIsUnmodifiable() {
        GameplayAsset a = new GameplayAsset("pkg", "uri", Map.of("k", "v"),
                null, "valid", "build-1");
        assertThrows(UnsupportedOperationException.class,
                () -> a.getMetadata().put("x", "y"));
    }
}