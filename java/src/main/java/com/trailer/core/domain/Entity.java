// Базовые абстракции

package com.trailer.core.domain;

import java.time.Instant;
import java.util.UUID;

public abstract class Entity {
    protected final String id;
    protected final Instant createdAt;

    protected Entity(String id) {
        this.id = (id != null) ? id : UUID.randomUUID().toString();
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
}

public abstract class ValueObject {
    // equals/hashCode по полям — реализуется в наследниках
}