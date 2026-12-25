"""
Мост Python -> Java-ядро.

Режимы:
  - CLI  (по умолчанию): java -jar target/trailer-core.jar <cmd> --input <json>
  - REST (опционально):  HTTP к запущенному Spring Boot сервису

Единый интерфейс:
  bridge.embargo_check(asset_ids, platform, date=None) -> dict
  bridge.platform_check(version, platform_spec)        -> dict
  bridge.transition(current_stage, to_stage,
                    actor_id, actor_role, comment="")  -> dict
  bridge.demo()                                        -> str

Все методы возвращают dict (успех) или бросают JavaBridgeError.
"""
from __future__ import annotations

import json
import os
import pathlib
import subprocess
import tempfile
import time
from dataclasses import dataclass
from typing import Any, Optional

try:
    import requests  # опционально, только для REST-режима
    _HAS_REQUESTS = True
except ImportError:
    _HAS_REQUESTS = False


class JavaBridgeError(RuntimeError):
    """Ошибка вызова Java-ядра (CLI или REST)."""


@dataclass
class BridgeConfig:
    mode: str = "cli"                       # "cli" | "rest"
    jar_path: Optional[pathlib.Path] = None
    java_bin: str = "java"
    rest_base_url: str = "http://localhost:8080"
    timeout_sec: int = 30
    retries: int = 2
    retry_delay_sec: float = 0.5


class JavaBridge:
    def __init__(self, config: Optional[BridgeConfig] = None):
        self.cfg = config or BridgeConfig()
        if self.cfg.mode not in ("cli", "rest"):
            raise ValueError(f"Unknown mode: {self.cfg.mode}")
        #if self.cfg.mode == "cli":
            #self._resolve_jar()

    # ------------------------------------------------------------------
    # Разрешение пути к jar
    # ------------------------------------------------------------------

    def _resolve_jar(self) -> pathlib.Path:
        if self.cfg.jar_path:
            jar = pathlib.Path(self.cfg.jar_path)
        else:
            # python/trailer_automation/java_bridge.py -> repo root
            repo_root = pathlib.Path(__file__).resolve().parents[2]
            jar = repo_root / "java" / "target" / "trailer-core.jar"
        if not jar.exists():
            raise JavaBridgeError(
                f"Java jar not found: {jar}. Run 'mvn -f java/pom.xml package' first."
            )
        return jar

    # ------------------------------------------------------------------
    # Низкоуровневый вызов
    # ------------------------------------------------------------------

    def _call_cli(self, command: str, payload: dict[str, Any]) -> dict[str, Any]:
        jar = self._resolve_jar()
        with tempfile.NamedTemporaryFile(
            "w", suffix=".json", delete=False, encoding="utf-8"
        ) as f:
            json.dump(payload, f, ensure_ascii=False)
            req_path = f.name

        try:
            last_err: Optional[Exception] = None
            for attempt in range(self.cfg.retries + 1):
                try:
                    proc = subprocess.run(
                        [self.cfg.java_bin, "-jar", str(jar),
                         command, "--input", req_path],
                        capture_output=True, text=True,
                        timeout=self.cfg.timeout_sec,
                    )
                    if proc.returncode != 0:
                        raise JavaBridgeError(
                            f"Java CLI failed ({proc.returncode}): "
                            f"{proc.stderr.strip()}"
                        )
                    out = proc.stdout.strip()
                    if not out:
                        raise JavaBridgeError("Java CLI returned empty stdout")
                    # берём последнюю строку, если в stdout попали логи
                    last_line = out.splitlines()[-1]
                    return json.loads(last_line)
                except (subprocess.TimeoutExpired, json.JSONDecodeError) as e:
                    last_err = e
                    if attempt < self.cfg.retries:
                        time.sleep(self.cfg.retry_delay_sec)
                        continue
            raise JavaBridgeError(f"CLI call failed after retries: {last_err}")
        finally:
            try:
                os.unlink(req_path)
            except OSError:
                pass

    def _call_rest(self, endpoint: str, payload: dict[str, Any]) -> dict[str, Any]:
        if not _HAS_REQUESTS:
            raise JavaBridgeError(
                "REST mode requires 'requests' package (pip install requests)"
            )
        url = self.cfg.rest_base_url.rstrip("/") + endpoint
        last_err: Optional[Exception] = None
        for attempt in range(self.cfg.retries + 1):
            try:
                resp = requests.post(url, json=payload, timeout=self.cfg.timeout_sec)
                if resp.status_code >= 400:
                    raise JavaBridgeError(
                        f"REST {endpoint} failed: {resp.status_code} {resp.text}"
                    )
                return resp.json()
            except (requests.RequestException, ValueError) as e:
                last_err = e
                if attempt < self.cfg.retries:
                    time.sleep(self.cfg.retry_delay_sec)
                    continue
        raise JavaBridgeError(f"REST call failed after retries: {last_err}")

    def _call(self, command: str, endpoint: str,
              payload: dict[str, Any]) -> dict[str, Any]:
        if self.cfg.mode == "cli":
            return self._call_cli(command, payload)
        return self._call_rest(endpoint, payload)

    # ------------------------------------------------------------------
    # Публичные методы
    # ------------------------------------------------------------------

    def embargo_check(self, asset_ids: list[str], platform: str,
                      date: Optional[str] = None) -> dict[str, Any]:
        payload: dict[str, Any] = {
            "assetIds": asset_ids,
            "platform": platform,
        }
        if date:
            payload["date"] = date
        return self._call("embargo-check", "/api/embargo/check", payload)

    def platform_check(self, version: dict[str, Any],
                       platform_spec: dict[str, Any]) -> dict[str, Any]:
        payload = {
            "projectId": version.get("projectId", "p"),
            "versionId": version.get("versionId", "v"),
            "kind": version.get("kind", "FINAL"),
            "specs": version.get("specs", {}),
            "platformSpec": platform_spec,
        }
        return self._call("platform-check", "/api/platform/check", payload)

    def transition(self, current_stage: str, to_stage: str,
                   actor_id: str, actor_role: str,
                   comment: str = "") -> dict[str, Any]:
        payload = {
            "currentStage": current_stage,
            "toStage": to_stage,
            "actorId": actor_id,
            "actorRole": actor_role,
            "comment": comment,
        }
        return self._call("transition", "/api/transition", payload)

    def demo(self) -> str:
        """Запускает полный сценарий A1->A5 и возвращает stdout."""
        jar = self._resolve_jar()
        proc = subprocess.run(
            [self.cfg.java_bin, "-jar", str(jar), "demo"],
            capture_output=True, text=True,
            timeout=self.cfg.timeout_sec,
        )
        if proc.returncode != 0:
            raise JavaBridgeError(
                f"demo failed ({proc.returncode}): {proc.stderr.strip()}"
            )
        return proc.stdout


# ----------------------------------------------------------------------
# Удобная фабрика
# ----------------------------------------------------------------------

def make_bridge(mode: str = "cli",
                jar_path: Optional[str] = None,
                rest_base_url: str = "http://localhost:8080") -> JavaBridge:
    cfg = BridgeConfig(
        mode=mode,
        jar_path=pathlib.Path(jar_path) if jar_path else None,
        rest_base_url=rest_base_url,
    )
    return JavaBridge(cfg)