package com.trailer.core.policy;

public interface MetricResolver {
    double resolve(String metric, TrailerVersion version);
}