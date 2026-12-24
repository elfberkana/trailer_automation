// Результат проверки

package com.trailer.core.domain;

public class QualityCheckResult extends Entity {
    private final String versionId;
    private final String criterionId;
    private final double value;
    private final boolean passed;

    public QualityCheckResult(String versionId, String criterionId,
                              double value, boolean passed) {
        super(null);
        this.versionId = versionId;
        this.criterionId = criterionId;
        this.value = value;
        this.passed = passed;
    }

    public String getVersionId() { return versionId; }
    public String getCriterionId() { return criterionId; }
    public double getValue() { return value; }
    public boolean isPassed() { return passed; }
}