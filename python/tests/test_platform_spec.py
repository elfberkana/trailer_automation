from trailer_automation.models import TrailerVersion, PlatformSpec
from trailer_automation.platform_spec import validate_platform, build_delivery_packages


def _version(**over):
    specs = dict(width=1920, height=1080, fps=60, codec="h264",
                 bitrate=8000, duration=60.0, file_size=50)
    specs.update(over)
    return TrailerVersion("v1", "p1", "FINAL", "u", specs)


def _spec(**over):
    base = dict(
        spec_id="sp1", platform="youtube", max_duration=120.0,
        resolutions=[(1920, 1080)], aspect_ratios=["16:9"],
        fps_options=[30, 60], codecs=["h264"],
        max_bitrate=10000, max_file_size=200,
    )
    base.update(over)
    return PlatformSpec(**base)


def test_valid():
    ok, errors = validate_platform(_version(), _spec())
    assert ok
    assert errors == []


def test_duration_exceeded():
    ok, errors = validate_platform(_version(duration=999.0), _spec())
    assert not ok
    assert any("duration" in e for e in errors)


def test_resolution_not_allowed():
    ok, errors = validate_platform(_version(width=1280, height=720), _spec())
    assert not ok
    assert any("resolution" in e for e in errors)


def test_aspect_ratio_not_allowed():
    ok, errors = validate_platform(_version(width=1080, height=1920), _spec())
    assert not ok


def test_codec_not_allowed():
    ok, errors = validate_platform(_version(codec="vp9"), _spec())
    assert not ok
    assert any("codec" in e for e in errors)


def test_bitrate_exceeded():
    ok, errors = validate_platform(_version(bitrate=99999), _spec())
    assert not ok


def test_file_size_exceeded():
    ok, errors = validate_platform(_version(file_size=999), _spec())
    assert not ok


def test_build_packages_multiple_platforms():
    v = _version()
    specs = {"youtube": _spec(), "steam": _spec(platform="steam", max_file_size=100)}
    packages = build_delivery_packages(v, specs, ["f1"])
    assert len(packages) == 2
    assert all(p.spec_valid for p in packages)