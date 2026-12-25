# Связка - замена алгоритма 4

from datetime import datetime
from .models import Brief, Asset, Scene, Draft, TrailerVersion, PlatformSpec, QualityCriterion
from .brief_validator import validate_package
from .embargo_checker import check_embargo
from .coverage_calc import compute_coverage
from .platform_spec import build_delivery_packages
from .quality_gates import evaluate_gate

def run_stage_a1(brief, assets, scenes, restrictions, platform, now=None):
    now = now or datetime.utcnow()
    val = validate_package(brief, assets, scenes, now)
    assets_by_id = {a.asset_id: a for a in assets}
    allowed, blocked = check_embargo(
        [a.asset_id for a in assets], assets_by_id, restrictions, platform, now
    )
    return {"validation": val, "embargo_allowed": allowed, "blocked": blocked}

def run_stage_a3(draft, scenes):
    cov, missing = compute_coverage(draft, scenes)
    return {"coverage": cov, "missing_by_scene": missing, "status": draft.status}

def run_stage_a4(version, criteria):
    gate_ok, score, results = evaluate_gate(version, criteria, "A4")
    return {"gate_ok": gate_ok, "score": score, "results": results}

def run_stage_a5(version, specs_by_platform, files, criteria, platform_check=None):
    allowed, blocked = check_embargo(
        version.specs.get("asset_ids", []), {}, {}, platform_check or "youtube"
    )
    packages = build_delivery_packages(version, specs_by_platform, files)
    return {
        "embargo_allowed": allowed,
        "blocked": blocked,
        "delivery_packages": packages,
    }