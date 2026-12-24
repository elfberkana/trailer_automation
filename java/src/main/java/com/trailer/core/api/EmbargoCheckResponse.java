package com.trailer.core.api;

import java.util.List;

public record EmbargoCheckResponse(
        boolean allowed,
        List<String> blockingAssets
) {}