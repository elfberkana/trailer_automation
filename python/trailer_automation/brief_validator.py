# Алгоритм 1: Валидация входного пакета

from dataclasses import dataclass, field
from typing import Iterable
from .models import Brief, Asset, Scene
from datetime import datetime

@dataclass
class ValidationResult:
    ok: bool
    missing_fields: list[str] = field(default_factory=list)
    blocked_assets: list[str] = field(default_factory=list)
    completeness_score: float = 0.0
    warnings: list[str] = field(default_factory=list)

REQUIRED_BRIEF_FIELDS = (
    "goal", "target_audience", "key_messages",
    "duration_target", "tone", "approved_by"
)

THRESHOLD = 0.95

def validate_brief(brief: Brief) -> list[str]:
    missing = []
    for f in REQUIRED_BRIEF_FIELDS:
        v = getattr(brief, f, None)
        if v is None or (isinstance(v, (list, str)) and len(v) == 0):
            missing.append(f)
    return missing

def validate_assets(assets: Iterable[Asset], now: datetime) -> tuple[list[str], list[str]]:
    blocked, warnings = [], []
    for a in assets:
        if a.embargo_until and a.embargo_until > now:
            blocked.append(a.asset_id)
        if a.license_status != "valid":
            blocked.append(a.asset_id)
        if not a.uri:
            warnings.append(f"{a.asset_id}: empty uri")
    return blocked, warnings

def validate_package(
    brief: Brief,
    assets: list[Asset],
    scenes: list[Scene],
    now: datetime | None = None
) -> ValidationResult:
    now = now or datetime.utcnow()
    missing = validate_brief(brief)

    required_ids = {aid for s in scenes for aid in s.required_assets}
    have_ids = {a.asset_id for a in assets}
    missing_assets = required_ids - have_ids

    blocked, warnings = validate_assets(assets, now)
    if missing_assets:
        warnings.append(f"missing required assets: {sorted(missing_assets)}")

    total_required = len(required_ids) or 1
    present = len(required_ids & have_ids)
    score = present / total_required

    ok = (not missing) and score >= THRESHOLD and not blocked
    return ValidationResult(
        ok=ok,
        missing_fields=missing,
        blocked_assets=blocked,
        completeness_score=round(score, 4),
        warnings=warnings,
    )