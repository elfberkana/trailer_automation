// Версия трейлера

public class TrailerVersion extends Entity {
    private final String projectId;
    private final String kind;           // DRAFT | FINAL
    private final String uri;
    private final Map<String, Object> specs; // width,height,fps,codec,bitrate,duration,file_size
    private Instant approvedAt;

    public TrailerVersion(String projectId, String kind, String uri, Map<String, Object> specs) {
        super(null);
        this.projectId = projectId;
        this.kind = kind;
        this.uri = uri;
        this.specs = specs;
    }

    public boolean isFinal() { return "FINAL".equals(kind); }
    public Map<String, Object> getSpecs() { return specs; }
    public String getProjectId() { return projectId; }
    public void approve() { this.approvedAt = Instant.now(); }
}