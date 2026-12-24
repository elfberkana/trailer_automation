package com.trailer.core.policy;

import com.trailer.core.domain.Asset;
import com.trailer.core.domain.ContentRestriction;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record EmbargoContext(
        List<String> assetIds,
        Map<String, Asset> assetsById,
        Map<String, List<ContentRestriction>> restrictionsByAsset,
        String platform,
        Instant date
) {}