# Алгоритм 3: Расчёт готовности черновика

from .models import Draft, Scene

def compute_coverage(draft: Draft, scenes: list[Scene]) -> tuple[float, dict]:
    draft_assets = set(draft.asset_ids)
    covered = 0
    missing_by_scene: dict[str, list[str]] = {}

    for s in scenes:
        req = set(s.required_assets)
        missing = sorted(req - draft_assets)
        if missing:
            missing_by_scene[s.scene_id] = missing
        else:
            covered += 1
            s.status = "covered"

    total = len(scenes) or 1
    coverage = round(covered / total * 100, 2)
    draft.coverage_percent = coverage
    draft.status = "READY_FOR_REVIEW" if coverage == 100.0 else "IN_PROGRESS"
    return coverage, missing_by_scene