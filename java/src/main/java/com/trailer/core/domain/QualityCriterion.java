// Критерий качества

package com.trailer.core.domain;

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

    public StageCode getStageCode() { return stageCode; }
    public String getName() { return name; }
    public String getMetric() { return metric; }
    public double getThreshold() { return threshold; }
    public double getWeight() { return weight; }
    public boolean isMandatory() { return mandatory; }
}