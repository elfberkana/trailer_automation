import pytest

from trailer_automation.models import (
    TrailerVersion, QualityCriterion,
)
from trailer_automation.quality_gates import evaluate_gate, compute_metric


def _version(**over):
    specs = dict(width=1920, height=1080, fps=60, codec="h264",
                 bitrate=8000, duration=60.0, file_size=50)
    specs.update(over)
    return TrailerVersion("v1", "p1", "FINAL", "u", specs)


def _criterion(metric, threshold, weight=1.0, mandatory=True, stage="A4"):
    return QualityCriterion("c1", stage, "name", metric,
                            threshold, weight, mandatory)


def test_all_pass():
    criteria = [
        _criterion("duration", 60.0),
        _criterion("bitrate", 6000.0, weight=0.5),
    ]
    ok, score, results = evaluate_gate(_version(), criteria, "A4")
    assert ok
    assert score == 1.0
    assert len(results) == 2


def test_mandatory_fail():
    criteria = [_criterion("duration", 999.0)]
    ok, score, _ = evaluate_gate(_version(), criteria, "A4")
    assert not ok


def test_optional_fail_keeps_gate_but_lowers_score():
    criteria = [
        _criterion("duration", 60.0, weight=1.0, mandatory=True),
        _criterion("bitrate", 99999.0, weight=1.0, mandatory=False),
    ]
    ok, score, _ = evaluate_gate(_version(), criteria, "A4")
    assert ok
    assert score == 0.5


def test_other_stage_criteria_ignored():
    criteria = [_criterion("duration", 999.0, stage="A1")]
    ok, score, results = evaluate_gate(_version(), criteria, "A4")
    assert ok
    assert results == []


def test_unknown_metric_raises():
    criteria = [_criterion("unknown", 1.0)]
    with pytest.raises(ValueError):
        evaluate_gate(_version(), criteria, "A4")


def test_compute_metric_duration():
    assert compute_metric("duration", _version()) == 60.0


def test_compute_metric_short_side():
    assert compute_metric("resolution_short_side", _version()) == 1080