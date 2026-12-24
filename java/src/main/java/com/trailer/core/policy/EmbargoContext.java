public record EmbargoContext(
        List<String> assetIds,
        Map<String, Asset> assetsById,
        Map<String, List<ContentRestriction>> restrictionsByAsset,
        String platform,
        Instant date
) {}