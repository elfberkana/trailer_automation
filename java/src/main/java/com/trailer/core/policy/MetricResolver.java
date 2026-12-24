package com.trailer.core.policy;

import com.trailer.core.domain.TrailerVersion;

public interface MetricResolver {
    double resolve(String metric, TrailerVersion version);
}