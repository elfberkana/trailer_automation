# Алгоритм 6: Оценка качества на контрольных точках

from datetime import datetime
from uuid import uuid4
from .models import QualityCriterion, QualityCheckResult

def compute_metric(metric: str, version) -> float:
    """Пример формул. В реальном проекте — расширяемая таблица."""
    sp = version.specs
    if metric == "duration":
        return sp["duration"]
    if metric == "bitrate":
        return sp["bitrate"]
    if metric == "resolution_short_side":
        return min(sp["width"], sp["height"])
    raise ValueError(f"unknown metric: {metric}")

def evaluate_gate(
    version,
    criteria: list[QualityCriterion],
    stage_code: str,
) -> tuple[bool, float, list[QualityCheckResult]]:
    results = []
    weighted_sum, total_weight = 0.0, 0.0
    mandatory_failed = False

    for c in criteria:
        if c.stage_code != stage_code:
            continue
        value = compute_metric(c.metric, version)
        passed = value >= c.threshold
        results.append(QualityCheckResult(
            check_id=str(uuid4()),
            version_id=version.version_id,
            criterion_id=c.criterion_id,
            value=value,
            passed=passed,
            checked_at=datetime.utcnow(),
        ))
        if c.mandatory and not passed:
            mandatory_failed = True
        if c.weight > 0:
            weighted_sum += c.weight * (1.0 if passed else 0.0)
            total_weight += c.weight

    score = weighted_sum / total_weight if total_weight else 0.0
    return (not mandatory_failed, round(score, 4), results)