// Состояние перехода

package com.trailer.core.state;

import com.trailer.core.domain.*;
import java.time.Instant;

public class StageTransition extends Entity {
    private final String projectId;
    private final StageCode from;
    private final StageCode to;
    private final String actorId;
    private final String decision; // APPROVE | REJECT
    private final String comment;
    private final Instant timestamp;

    public StageTransition(String projectId, StageCode from, StageCode to,
                           String actorId, String decision, String comment) {
        super(null);
        this.projectId = projectId;
        this.from = from;
        this.to = to;
        this.actorId = actorId;
        this.decision = decision;
        this.comment = comment;
        this.timestamp = Instant.now();
    }
    // геттеры
}