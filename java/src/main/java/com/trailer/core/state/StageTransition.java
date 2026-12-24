// Состояние перехода

package com.trailer.core.state;

import com.trailer.core.domain.Entity;
import com.trailer.core.domain.StageCode;

import java.time.Instant;
import java.util.Objects;

public class StageTransition extends Entity {

    private final String projectId;
    private final StageCode from;
    private final StageCode to;
    private final String actorId;
    private final String actorRole;
    private final String decision;   // APPROVE | REJECT
    private final String comment;
    private final Instant timestamp;

    public StageTransition(String projectId, StageCode from, StageCode to,
                           String actorId, String actorRole,
                           String decision, String comment) {
        super(null);
        this.projectId = projectId;
        this.from = from;
        this.to = to;
        this.actorId = actorId;
        this.actorRole = actorRole;
        this.decision = decision;
        this.comment = comment;
        this.timestamp = Instant.now();
    }

    public String getProjectId() { return projectId; }
    public StageCode getFrom() { return from; }
    public StageCode getTo() { return to; }
    public String getActorId() { return actorId; }
    public String getActorRole() { return actorRole; }
    public String getDecision() { return decision; }
    public String getComment() { return comment; }
    public Instant getTimestamp() { return timestamp; }

    /** Ключ идемпотентности: повторный вызов с теми же параметрами не создаёт дубль. */
    public String idempotencyKey() {
        return projectId + "|" + from + "|" + to + "|" + actorId + "|" + decision;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StageTransition that)) return false;
        return Objects.equals(idempotencyKey(), that.idempotencyKey());
    }

    @Override
    public int hashCode() {
        return Objects.hash(idempotencyKey());
    }
}