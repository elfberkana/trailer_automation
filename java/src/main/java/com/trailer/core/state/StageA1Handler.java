package com.trailer.core.state;

import com.trailer.core.domain.*;
import java.util.*;

public class StageA1Handler implements StageHandler {
    @Override public StageCode supportedStage() { return StageCode.A1; }

    @Override
    public List<String> entryCriteria(TrailerProject p) {
        return p.getBrief() == null ? List.of("Brief required") : List.of();
    }

    @Override
    public List<String> exitCriteria(TrailerProject p) {
        List<String> errors = new ArrayList<>();
        if (p.getBrief() == null) errors.add("Brief is missing");
        if (p.getBrief() != null && p.getBrief().getApprovedBy() == null)
            errors.add("Brief is not approved");
        return errors;
    }
}