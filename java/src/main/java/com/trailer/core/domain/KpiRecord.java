package com.trailer.core.domain;

import java.time.Instant;

public class KpiRecord extends Entity {
    private final String deliveryId;
    private final String platform;
    private final long views;
    private final double retention;
    private final double ctr;
    private final Instant measuredAt;

    public KpiRecord(String deliveryId, String platform, long views,
                     double retention, double ctr) {
        super(null);
        this.deliveryId = deliveryId;
        this.platform = platform;
        this.views = views;
        this.retention = retention;
        this.ctr = ctr;
        this.measuredAt = Instant.now();
    }

    public String getDeliveryId() { return deliveryId; }
    public String getPlatform() { return platform; }
    public long getViews() { return views; }
    public double getRetention() { return retention; }
    public double getCtr() { return ctr; }
    public Instant getMeasuredAt() { return measuredAt; }
}