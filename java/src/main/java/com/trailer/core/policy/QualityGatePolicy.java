public interface QualityGatePolicy {
    GateResult evaluate(TrailerVersion version, List<QualityCriterion> criteria, StageCode stage);
}