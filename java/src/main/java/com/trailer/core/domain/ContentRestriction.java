// Сущность ограничения

public class ContentRestriction extends Entity {
    private final String assetId;
    private final RestrictionType type;
    private final Instant visibleFrom;
    private final Instant visibleUntil;
    private final Set<String> allowedPlatforms;
    private final Severity severity;

    public ContentRestriction(String assetId, RestrictionType type,
                              Instant from, Instant until,
                              Set<String> platforms, Severity severity) {
        super(null);
        this.assetId = assetId;
        this.type = type;
        this.visibleFrom = from;
        this.visibleUntil = until;
        this.allowedPlatforms = platforms;
        this.severity = severity;
    }

    public boolean isActiveFor(String platform, Instant date) {
        boolean timeOk = (visibleFrom == null || !date.isBefore(visibleFrom))
                && (visibleUntil == null || !date.isAfter(visibleUntil));
        boolean platformOk = allowedPlatforms.isEmpty() || allowedPlatforms.contains(platform);
        return timeOk && platformOk;
    }
    public boolean isBlocking() { return severity == Severity.BLOCKING; }
    public String getAssetId() { return assetId; }
}