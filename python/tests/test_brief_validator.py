from datetime import datetime, timedelta

from trailer_automation.models import Brief, Asset, Scene
from trailer_automation.brief_validator import validate_package, validate_brief


def _brief(**over):
    base = dict(
        brief_id="b1", project_id="p1", goal="g",
        target_audience="a", key_messages=["m"],
        duration_target=30.0, tone="tone",
        constraints=[], approved_by="prod",
    )
    base.update(over)
    return Brief(**base)


def _scene(required):
    return Scene("s1", "sc1", 1, 10.0, required, "d")


def _asset(aid, embargo=None, license="valid", uri="u"):
    return Asset(aid, "pkg", "gameplay", uri, {}, embargo, license)


def test_valid_package_ok():
    b = _brief()
    assets = [_asset("a1")]
    scenes = [_scene(["a1"])]
    res = validate_package(b, assets, scenes)
    assert res.ok
    assert res.completeness_score == 1.0


def test_missing_brief_field():
    b = _brief(goal="")
    res = validate_package(b, [_asset("a1")], [_scene(["a1"])])
    assert not res.ok
    assert "goal" in res.missing_fields


def test_missing_asset_lowers_score():
    b = _brief()
    res = validate_package(b, [_asset("a1")], [_scene(["a1", "a2"])])
    assert not res.ok
    assert res.completeness_score == 0.5


def test_embargo_blocks_asset():
    b = _brief()
    future = datetime.utcnow() + timedelta(days=1)
    res = validate_package(b, [_asset("a1", embargo=future)], [_scene(["a1"])])
    assert not res.ok
    assert "a1" in res.blocked_assets


def test_invalid_license_blocks_asset():
    b = _brief()
    res = validate_package(b, [_asset("a1", license="expired")], [_scene(["a1"])])
    assert not res.ok


def test_empty_uri_warning():
    b = _brief()
    res = validate_package(b, [_asset("a1", uri="")], [_scene(["a1"])])
    assert any("empty uri" in w for w in res.warnings)