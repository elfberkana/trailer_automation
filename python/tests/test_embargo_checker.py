from datetime import datetime, timedelta

from trailer_automation.models import Asset, ContentRestriction
from trailer_automation.embargo_checker import check_embargo

NOW = datetime(2026, 12, 24)


def _asset(aid, embargo=None):
    return Asset(aid, "pkg", "gameplay", "u", {}, embargo, "valid")


def _restriction(aid, frm, until, platforms, severity="blocking"):
    return ContentRestriction("r1", aid, "NDA", frm, until, platforms, severity)


def test_allowed_no_restrictions():
    a = _asset("a1")
    ok, blocked = check_embargo(["a1"], {"a1": a}, {}, "youtube", NOW)
    assert ok
    assert blocked == []


def test_blocked_by_asset_embargo():
    a = _asset("a1", embargo=NOW + timedelta(hours=1))
    ok, blocked = check_embargo(["a1"], {"a1": a}, {}, "youtube", NOW)
    assert not ok
    assert blocked == ["a1"]


def test_blocked_by_active_restriction():
    a = _asset("a1")
    r = _restriction("a1", NOW - timedelta(hours=1),
                     NOW + timedelta(hours=1), ["youtube"])
    ok, blocked = check_embargo(["a1"], {"a1": a},
                                {"a1": [r]}, "youtube", NOW)
    assert not ok


def test_allowed_if_restriction_is_warning():
    a = _asset("a1")
    r = _restriction("a1", NOW - timedelta(hours=1),
                     NOW + timedelta(hours=1), ["youtube"],
                     severity="warning")
    ok, _ = check_embargo(["a1"], {"a1": a}, {"a1": [r]}, "youtube", NOW)
    assert ok


def test_allowed_if_platform_not_in_allowed_list():
    a = _asset("a1")
    r = _restriction("a1", NOW - timedelta(hours=1),
                     NOW + timedelta(hours=1), ["youtube"])
    ok, _ = check_embargo(["a1"], {"a1": a}, {"a1": [r]}, "steam", NOW)
    assert ok


def test_unknown_asset_ignored():
    ok, blocked = check_embargo(["missing"], {}, {}, "youtube", NOW)
    assert ok
    assert blocked == []