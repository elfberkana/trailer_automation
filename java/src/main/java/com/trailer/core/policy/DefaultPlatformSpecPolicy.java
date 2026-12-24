// Реализация политики, алгоритм 5: проверка платформенных спецификаций и сборка пакета доставки

package com.trailer.core.policy;

import com.trailer.core.domain.*;
import java.util.*;

public class DefaultPlatformSpecPolicy implements PlatformSpecPolicy {
    @Override
    public PolicyResult validate(TrailerVersion v, PlatformSpec s) {
        List<String> errors = new ArrayList<>();
        Map<String, Object> sp = v.getSpecs();

        double duration = ((Number) sp.get("duration")).doubleValue();
        if (duration > s.getMaxDuration())
            errors.add("duration " + duration + " > " + s.getMaxDuration());

        int w = ((Number) sp.get("width")).intValue();
        int h = ((Number) sp.get("height")).intValue();
        Resolution res = new Resolution(w, h);
        if (!s.getResolutions().contains(res))
            errors.add("resolution " + res + " not allowed");

        double ratio = (double) w / h;
        boolean ratioOk = s.getAspectRatios().stream()
                .map(this::parseRatio)
                .anyMatch(r -> Math.abs(r - ratio) < 1e-3);
        if (!ratioOk) errors.add("aspect ratio not allowed");

        String codec = String.valueOf(sp.get("codec"));
        if (!s.getCodecs().contains(codec))
            errors.add("codec " + codec + " not allowed");

        int bitrate = ((Number) sp.get("bitrate")).intValue();
        if (bitrate > s.getMaxBitrate())
            errors.add("bitrate " + bitrate + " > " + s.getMaxBitrate());

        int size = ((Number) sp.get("file_size")).intValue();
        if (size > s.getMaxFileSize())
            errors.add("file_size " + size + " > " + s.getMaxFileSize());

        return errors.isEmpty() ? PolicyResult.ok() : PolicyResult.blocked(errors);
    }

    private double parseRatio(String s) {
        String[] p = s.split(":");
        return Double.parseDouble(p[0]) / Double.parseDouble(p[1]);
    }
}