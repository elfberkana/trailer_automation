package com.trailer.core.policy;

import com.trailer.core.domain.TrailerVersion;

import java.util.Map;

public class DefaultMetricResolver implements MetricResolver {
    @Override
    public double resolve(String metric, TrailerVersion v) {
        Map<String, Object> sp = v.getSpecs();
        return switch (metric) {
            case "duration" -> ((Number) sp.get("duration")).doubleValue();
            case "bitrate"  -> ((Number) sp.get("bitrate")).intValue();
            case "resolution_short_side" ->
                    Math.min(((Number) sp.get("width")).intValue(),
                            ((Number) sp.get("height")).intValue());
            default -> throw new IllegalArgumentException("Unknown metric: " + metric);
        };
    }
}