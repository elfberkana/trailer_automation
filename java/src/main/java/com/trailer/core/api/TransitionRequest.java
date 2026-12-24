package com.trailer.core.api;

import java.util.List;

public record TransitionRequest(
        String projectId,
        String toStage,
        String actorRole
) {}