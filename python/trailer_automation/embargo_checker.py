# Алгоритм 2: Проверка ограничений на показ контента

from datetime import datetime
from typing import Iterable
from .models import Asset, ContentRestriction

def is_restriction_active(r: ContentRestriction, platform: str, date: datetime) -> bool:
    if r.visible_from and date < r.visible_from:
        return False
    if r.visible_until and date > r.visible_until:
        return False
    if r.allowed_platforms and platform not in r.allowed_platforms:
        return False
    return True

def check_embargo(
    version_asset_ids: Iterable[str],
    assets_by_id: dict[str, Asset],
    restrictions_by_asset: dict[str, list[ContentRestriction]],
    platform: str,
    date: datetime | None = None,
) -> tuple[bool, list[str]]:
    """Возвращает (allowed, blocking_asset_ids)."""
    date = date or datetime.utcnow()
    blocking = []
    for aid in version_asset_ids:
        asset = assets_by_id.get(aid)
        if asset is None:
            continue
        if asset.embargo_until and asset.embargo_until > date:
            blocking.append(aid)
            continue
        for r in restrictions_by_asset.get(aid, []):
            if is_restriction_active(r, platform, date) and r.severity == "blocking":
                blocking.append(aid)
                break
    return (len(blocking) == 0, blocking)