// Критерий качества

public class QualityCriterion extends Entity {
    private final StageCode stageCode;
    private final String name;
    private final String metric;
    private final double threshold;
    private final double weight;
    private final boolean mandatory;

    public QualityCriterion(StageCode stageCode, String name, String metric,
                            double threshold, double weight, boolean mandatory) {
        super(null);
        this.stageCode = stageCode;
        this.name = name;
        this.metric = metric;
        this.threshold = threshold;
        this.weight = weight;
        this.mandatory = mandatory;
    }
    // геттеры
}