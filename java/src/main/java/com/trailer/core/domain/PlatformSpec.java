// Сущность спецификации

package com.trailer.core.domain;

import java.util.Collections;
import java.util.List;

public class PlatformSpec extends Entity {
    private final String platform;
    private final double maxDuration;
    private final List<Resolution> resolutions;
    private final List<String> aspectRatios;
    private final List<Integer> fpsOptions;
    private final List<String> codecs;
    private final int maxBitrate;
    private final int maxFileSize;

    public PlatformSpec(String platform, double maxDuration,
                        List<Resolution> resolutions,
                        List<String> aspectRatios,
                        List<Integer> fpsOptions,
                        List<String> codecs,
                        int maxBitrate, int maxFileSize) {
        super(null);
        this.platform = platform;
        this.maxDuration = maxDuration;
        this.resolutions = resolutions;
        this.aspectRatios = aspectRatios;
        this.fpsOptions = fpsOptions;
        this.codecs = codecs;
        this.maxBitrate = maxBitrate;
        this.maxFileSize = maxFileSize;
    }

    public String getPlatform() { return platform; }
    public double getMaxDuration() { return maxDuration; }
    public List<Resolution> getResolutions() {
        return Collections.unmodifiableList(resolutions);
    }
    public List<String> getAspectRatios() {
        return Collections.unmodifiableList(aspectRatios);
    }
    public List<Integer> getFpsOptions() {
        return Collections.unmodifiableList(fpsOptions);
    }
    public List<String> getCodecs() {
        return Collections.unmodifiableList(codecs);
    }
    public int getMaxBitrate() { return maxBitrate; }
    public int getMaxFileSize() { return maxFileSize; }
}