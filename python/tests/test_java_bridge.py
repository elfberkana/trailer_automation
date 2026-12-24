import json
import pathlib

import pytest

from trailer_automation.java_bridge import (
    JavaBridge, JavaBridgeError, make_bridge,
)

REPO_ROOT = pathlib.Path(__file__).resolve().parents[2]
JAR = REPO_ROOT / "java" / "target" / "trailer-core.jar"


@pytest.fixture(scope="module")
def bridge():
    if not JAR.exists():
        pytest.skip(f"Java jar not built: {JAR}")
    return make_bridge(mode="cli", jar_path=str(JAR))


def test_missing_jar_raises(tmp_path):
    b = make_bridge(mode="cli", jar_path=str(tmp_path / "nope.jar"))
    with pytest.raises(JavaBridgeError):
        b._resolve_jar()


def test_unknown_mode_raises():
    with pytest.raises(ValueError):
        make_bridge(mode="ftp")


def test_demo_runs(bridge):
    out = bridge.demo()
    assert "=== Demo: A1 -> A5 ===" in out
    assert "Current stage: A5" in out


def test_embargo_check_via_bridge(bridge):
    res = bridge.embargo_check(
        ["a1", "a2"], "youtube", "2026-12-24T00:00:00Z")
    assert res["allowed"] is True


def test_platform_check_valid(bridge):
    v = {
        "projectId": "p1", "versionId": "v1", "kind": "FINAL",
        "specs": {"width": 1920, "height": 1080, "fps": 60,
                  "codec": "h264", "bitrate": 8000,
                  "duration": 60.0, "file_size": 50},
    }
    spec = {
        "platform": "youtube", "maxDuration": 120.0,
        "resolution": {"width": 1920, "height": 1080},
        "aspectRatio": "16:9", "fps": 60,
        "codec": "h264", "maxBitrate": 10000, "maxFileSize": 200,
    }
    res = bridge.platform_check(v, spec)
    assert res["allowed"] is True


def test_platform_check_invalid_codec(bridge):
    v = {
        "projectId": "p1", "versionId": "v1", "kind": "FINAL",
        "specs": {"width": 1920, "height": 1080, "fps": 60,
                  "codec": "vp9", "bitrate": 8000,
                  "duration": 60.0, "file_size": 50},
    }
    spec = {
        "platform": "youtube", "maxDuration": 120.0,
        "resolution": {"width": 1920, "height": 1080},
        "aspectRatio": "16:9", "fps": 60,
        "codec": "h264", "maxBitrate": 10000, "maxFileSize": 200,
    }
    res = bridge.platform_check(v, spec)
    assert res["allowed"] is False


def test_transition_missing_brief(bridge):
    res = bridge.transition("A1", "A2", "u1", "PRODUCER", "")
    assert res["allowed"] is False
    assert any("Brief" in r for r in res["reasons"])