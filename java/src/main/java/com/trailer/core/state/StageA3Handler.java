package com.trailer.core.state;

import com.trailer.core.domain.*;
import java.util.*;

public class StageA3Handler implements StageHandler {
    @Override public StageCode supportedStage() { return StageCode.A3; }

    @Override
    public List<String> entryCriteria(TrailerProject p) {
        return List.of();
    }

    @Override
    public List<String> exitCriteria(TrailerProject p) {
        List<String> errors = new ArrayList<>();
        boolean hasDraft = p.getVersions().stream()
                .anyMatch(v -> "DRAFT".equals(v.getKind()));
        if (!hasDraft) errors.add("Draft version is missing");
        return errors;
    }
}