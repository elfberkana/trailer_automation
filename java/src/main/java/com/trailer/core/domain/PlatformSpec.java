// Сущность спецификации

public class PlatformSpec extends Entity {
    private final String platform;
    private final double maxDuration;
    private final List<Resolution> resolutions;
    private final List<String> aspectRatios;
    private final List<Integer> fpsOptions;
    private final List<String> codecs;
    private final int maxBitrate;
    private final int maxFileSize;

    public PlatformSpec(String platform, double maxDuration,
                        List<Resolution> resolutions, List<String> aspectRatios,
                        List<Integer> fpsOptions, List<String> codecs,
                        int maxBitrate, int maxFileSize) {
        super(null);
        this.platform = platform;
        this.maxDuration = maxDuration;
        this.resolutions = resolutions;
        this.aspectRatios = aspectRatios;
        this.fpsOptions = fpsOptions;
        this.codecs = codecs;
        this.maxBitrate = maxBitrate;
        this.maxFileSize = maxFileSize;
    }
    // геттеры
}