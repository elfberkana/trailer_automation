package com.trailer.core.api;

import java.util.List;

public record EmbargoCheckRequest(
        List<String> assetIds,
        String platform,
        java.time.Instant date
) {}