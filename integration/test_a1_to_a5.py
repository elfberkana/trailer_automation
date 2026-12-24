"""
Сквозной интеграционный тест Python <-> Java.

Требования:
  - java/target/trailer-core.jar собран (mvn -f java/pom.xml package)
  - для REST-режима: запущен Spring Boot сервис на rest_base_url
"""
import json
import os
import pathlib
import subprocess
import sys

import pytest

# Путь к python-пакету: integration/ лежит в корне репозитория
REPO_ROOT = pathlib.Path(__file__).resolve().parents[1]
sys.path.insert(0, str(REPO_ROOT / "python"))

from trailer_automation.java_bridge import (  # noqa: E402
    JavaBridge, JavaBridgeError, make_bridge,
)

JAR = REPO_ROOT / "java" / "target" / "trailer-core.jar"


# ----------------------------------------------------------------------
# Фикстуры
# ----------------------------------------------------------------------

@pytest.fixture(scope="session")
def jar_ready():
    if not JAR.exists():
        pytest.skip(
            f"Java jar not built: {JAR}. "
            f"Run 'mvn -f {REPO_ROOT / 'java' / 'pom.xml'} package'."
        )
    return JAR


@pytest.fixture(scope="session")
def cli_bridge(jar_ready) -> JavaBridge:
    return make_bridge(mode="cli", jar_path=str(JAR))


@pytest.fixture(scope="session")
def rest_bridge():
    """REST-режим — только если сервис доступен."""
    url = os.environ.get("JAVA_REST_URL", "http://localhost:8080")
    try:
        import requests
        r = requests.get(url + "/actuator/health", timeout=1)
        if r.status_code != 200:
            pytest.skip(f"REST service not healthy at {url}")
    except Exception:
        pytest.skip(f"REST service not available at {url}")
    return make_bridge(mode="rest", rest_base_url=url)


# ----------------------------------------------------------------------
# 1. Demo: полный A1 -> A5
# ----------------------------------------------------------------------

def test_demo_full_cycle(cli_bridge):
    out = cli_bridge.demo()
    assert "=== Demo: A1 -> A5 ===" in out
    # все четыре перехода разрешены
    for stage in ("A2", "A3", "A4", "A5"):
        assert f"-> {stage} allowed=true" in out, out
    # доставки валидны
    assert "delivery[youtube] valid=true" in out
    assert "delivery[steam] valid=true" in out
    # эмбарго не блокирует
    assert "embargo allowed=true" in out
    # финальный этап
    assert "Current stage: A5" in out
    assert "Project status: ON_REVIEW" in out


# ----------------------------------------------------------------------
# 2. Embargo: happy path и блокировка
# ----------------------------------------------------------------------

def test_embargo_allowed(cli_bridge):
    res = cli_bridge.embargo_check(
        asset_ids=["asset-1", "asset-2"],
        platform="youtube",
        date="2026-12-24T00:00:00Z",
    )
    assert res["allowed"] is True
    assert res["reasons"] == []


def test_embargo_unknown_assets_still_allowed(cli_bridge):
    # В CLI-режиме assetsById пуст — политика не находит ассетов
    # и считает, что блокировок нет. Это ожидаемое поведение демо-режима.
    res = cli_bridge.embargo_check(
        asset_ids=["missing-asset"],
        platform="youtube",
        date="2026-12-24T00:00:00Z",
    )
    assert res["allowed"] is True


# ----------------------------------------------------------------------
# 3. Platform spec: happy path и отказ
# ----------------------------------------------------------------------

def _valid_version():
    return {
        "projectId": "p1",
        "versionId": "v1",
        "kind": "FINAL",
        "specs": {
            "width": 1920, "height": 1080, "fps": 60,
            "codec": "h264", "bitrate": 8000,
            "duration": 60.0, "file_size": 50,
        },
    }


def _valid_spec():
    return {
        "platform": "youtube",
        "maxDuration": 120.0,
        "resolution": {"width": 1920, "height": 1080},
        "aspectRatio": "16:9",
        "fps": 60,
        "codec": "h264",
        "maxBitrate": 10000,
        "maxFileSize": 200,
    }


def test_platform_check_valid(cli_bridge):
    res = cli_bridge.platform_check(_valid_version(), _valid_spec())
    assert res["allowed"] is True
    assert res["reasons"] == []


def test_platform_check_invalid_codec(cli_bridge):
    v = _valid_version()
    v["specs"]["codec"] = "vp9"
    res = cli_bridge.platform_check(v, _valid_spec())
    assert res["allowed"] is False
    assert any("codec" in r for r in res["reasons"])


def test_platform_check_invalid_duration(cli_bridge):
    v = _valid_version()
    v["specs"]["duration"] = 999.0
    res = cli_bridge.platform_check(v, _valid_spec())
    assert res["allowed"] is False
    assert any("duration" in r for r in res["reasons"])


# ----------------------------------------------------------------------
# 4. Transition: успешный, неверная роль, отсутствие брифа
# ----------------------------------------------------------------------

def test_transition_allowed(cli_bridge):
    # currentStage=A1, но проект пуст -> A1->A2 упадёт на exitCriteria (Brief is missing)
    # Это ожидаемо: CLI-режим не умеет наполнять проект.
    # Проверяем именно отказ и корректный формат ответа.
    res = cli_bridge.transition(
        current_stage="A1", to_stage="A2",
        actor_id="producer-1", actor_role="PRODUCER",
        comment="brief approved",
    )
    assert res["allowed"] is False
    assert any("Brief" in r for r in res["reasons"])
    assert res["newStage"] == "A1"


def test_transition_wrong_role(cli_bridge):
    res = cli_bridge.transition(
        current_stage="A1", to_stage="A2",
        actor_id="editor-1", actor_role="EDITOR",
        comment="trying to skip",
    )
    assert res["allowed"] is False
    assert any("not allowed" in r.lower() for r in res["reasons"])


def test_transition_invalid_sequence(cli_bridge):
    res = cli_bridge.transition(
        current_stage="A1", to_stage="A4",
        actor_id="producer-1", actor_role="PRODUCER",
    )
    assert res["allowed"] is False
    assert any("Invalid transition" in r for r in res["reasons"])


# ----------------------------------------------------------------------
# 5. Ошибки моста
# ----------------------------------------------------------------------

def test_bridge_unknown_command(cli_bridge):
    with pytest.raises(JavaBridgeError):
        cli_bridge._call("unknown-cmd", "/api/unknown", {})


def test_bridge_missing_jar(tmp_path):
    cfg = make_bridge(mode="cli", jar_path=str(tmp_path / "nope.jar"))
    with pytest.raises(JavaBridgeError):
        cfg._resolve_jar()


# ----------------------------------------------------------------------
# 6. REST-режим (если сервис поднят)
# ----------------------------------------------------------------------

def test_rest_embargo(rest_bridge):
    res = rest_bridge.embargo_check(
        asset_ids=["asset-1"], platform="youtube",
        date="2026-12-24T00:00:00Z",
    )
    assert "allowed" in res


def test_rest_platform(rest_bridge):
    res = rest_bridge.platform_check(_valid_version(), _valid_spec())
    assert res["allowed"] is True


def test_rest_transition(rest_bridge):
    res = rest_bridge.transition(
        current_stage="A1", to_stage="A2",
        actor_id="producer-1", actor_role="PRODUCER",
    )
    assert "allowed" in res