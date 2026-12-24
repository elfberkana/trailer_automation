// Матрица «роль -> разрешённые переходы на этап»
// Соответствие ролям из IDEF0: продюсер, режиссёр, маркетолог, бренд-менеджер, монтажёр, VFX, звукорежиссёр

package com.trailer.core.state;

import com.trailer.core.domain.StageCode;

import java.util.*;

public class RoleMatrix {

    private final Map<StageCode, Set<String>> allowedRoles = new EnumMap<>(StageCode.class);

    public RoleMatrix() {
        // Значения по умолчанию; можно переопределить через register(...)
        allow(StageCode.A1, "PRODUCER", "DIRECTOR");
        allow(StageCode.A2, "PRODUCER", "DIRECTOR", "MARKETER");
        allow(StageCode.A3, "DIRECTOR", "EDITOR", "VFX_ARTIST", "SOUND_ENGINEER");
        allow(StageCode.A4, "DIRECTOR", "EDITOR", "VFX_ARTIST", "SOUND_ENGINEER", "MARKETER");
        allow(StageCode.A5, "PRODUCER", "MARKETER", "BRAND_MANAGER");
    }

    public RoleMatrix allow(StageCode stage, String... roles) {
        allowedRoles.computeIfAbsent(stage, k -> new HashSet<>())
                .addAll(Arrays.asList(roles));
        return this;
    }

    public boolean isAllowed(StageCode stage, String role) {
        if (role == null) return false;
        return allowedRoles.getOrDefault(stage, Set.of()).contains(role);
    }

    public Set<String> rolesFor(StageCode stage) {
        return Collections.unmodifiableSet(
                allowedRoles.getOrDefault(stage, Set.of()));
    }
}