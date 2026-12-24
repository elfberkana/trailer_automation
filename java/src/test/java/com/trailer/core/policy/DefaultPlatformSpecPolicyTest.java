package com.trailer.core.policy;

import com.trailer.core.domain.*;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DefaultPlatformSpecPolicyTest {

    private final DefaultPlatformSpecPolicy policy = new DefaultPlatformSpecPolicy();

    private TrailerVersion version(Map<String, Object> specs) {
        return new TrailerVersion("p1", "FINAL", "uri", specs);
    }

    private PlatformSpec spec() {
        return new PlatformSpec("youtube", 120.0,
                List.of(new Resolution(1920, 1080)),
                List.of("16:9"), List.of(30, 60),
                List.of("h264"), 10000, 200);
    }

    private Map<String, Object> validSpecs() {
        Map<String, Object> m = new HashMap<>();
        m.put("width", 1920); m.put("height", 1080);
        m.put("fps", 60); m.put("codec", "h264");
        m.put("bitrate", 8000); m.put("duration", 60.0);
        m.put("file_size", 50);
        return m;
    }

    @Test
    void validSpecsPass() {
        PolicyResult r = policy.validate(version(validSpecs()), spec());
        assertTrue(r.allowed(), r.reasons().toString());
    }

    @Test
    void durationTooLongFails() {
        Map<String, Object> s = validSpecs();
        s.put("duration", 999.0);
        PolicyResult r = policy.validate(version(s), spec());
        assertFalse(r.allowed());
        assertTrue(r.reasons().stream().anyMatch(x -> x.contains("duration")));
    }

    @Test
    void wrongResolutionFails() {
        Map<String, Object> s = validSpecs();
        s.put("width", 1280); s.put("height", 720);
        PolicyResult r = policy.validate(version(s), spec());
        assertFalse(r.allowed());
        assertTrue(r.reasons().stream().anyMatch(x -> x.contains("resolution")));
    }

    @Test
    void wrongCodecFails() {
        Map<String, Object> s = validSpecs();
        s.put("codec", "vp9");
        PolicyResult r = policy.validate(version(s), spec());
        assertFalse(r.allowed());
        assertTrue(r.reasons().stream().anyMatch(x -> x.contains("codec")));
    }

    @Test
    void bitrateTooHighFails() {
        Map<String, Object> s = validSpecs();
        s.put("bitrate", 99999);
        PolicyResult r = policy.validate(version(s), spec());
        assertFalse(r.allowed());
    }

    @Test
    void fileSizeTooBigFails() {
        Map<String, Object> s = validSpecs();
        s.put("file_size", 999);
        PolicyResult r = policy.validate(version(s), spec());
        assertFalse(r.allowed());
    }
}