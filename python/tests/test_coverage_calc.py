from trailer_automation.models import Draft, Scene
from trailer_automation.coverage_calc import compute_coverage


def _draft(asset_ids):
    return Draft("d1", "p1", "1.0", "tl", asset_ids)


def _scene(sid, required):
    return Scene(sid, "sc1", 1, 10.0, required, "d")


def test_full_coverage():
    d = _draft(["a1", "a2"])
    scenes = [_scene("s1", ["a1"]), _scene("s2", ["a2"])]
    cov, missing = compute_coverage(d, scenes)
    assert cov == 100.0
    assert d.status == "READY_FOR_REVIEW"
    assert missing == {}


def test_partial_coverage():
    d = _draft(["a1"])
    scenes = [_scene("s1", ["a1"]), _scene("s2", ["a2"])]
    cov, missing = compute_coverage(d, scenes)
    assert cov == 50.0
    assert d.status == "IN_PROGRESS"
    assert "s2" in missing
    assert missing["s2"] == ["a2"]


def test_empty_scenes():
    d = _draft([])
    cov, _ = compute_coverage(d, [])
    assert cov == 0.0
    assert d.status == "IN_PROGRESS"


def test_scene_status_updated():
    d = _draft(["a1"])
    s1 = _scene("s1", ["a1"])
    s2 = _scene("s2", ["a2"])
    compute_coverage(d, [s1, s2])
    assert s1.status == "covered"
    assert s2.status == "pending"