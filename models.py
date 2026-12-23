# Общие структуры данных

from dataclasses import dataclass, field
from datetime import datetime
from typing import Optional

@dataclass
class Brief:
    brief_id: str
    project_id: str
    goal: str
    target_audience: str
    key_messages: list[str]
    duration_target: float
    tone: str
    constraints: list[str] = field(default_factory=list)
    approved_by: Optional[str] = None
    approved_at: Optional[datetime] = None

@dataclass
class ContentRestriction:
    restriction_id: str
    asset_id: str
    type: str                       # NDA | embargo | spoiler
    visible_from: Optional[datetime]
    visible_until: Optional[datetime]
    allowed_platforms: list[str]
    severity: str                   # blocking | warning

@dataclass
class Asset:
    asset_id: str
    package_id: str
    type: str                       # gameplay | vfx | sfx | music | logo | font
    uri: str
    metadata: dict
    embargo_until: Optional[datetime] = None
    license_status: str = "valid"

@dataclass
class Scene:
    scene_id: str
    scenario_id: str
    order: int
    duration_sec: float
    required_assets: list[str]
    description: str
    status: str = "pending"

@dataclass
class Draft:
    draft_id: str
    project_id: str
    version: str
    timeline_ref: str
    asset_ids: list[str]           # какие ассеты реально вошли
    coverage_percent: float = 0.0
    status: str = "IN_PROGRESS"

@dataclass
class TrailerVersion:
    version_id: str
    project_id: str
    kind: str                       # draft | final
    uri: str
    specs: dict                     # resolution, fps, codec, bitrate, duration, file_size
    approved_at: Optional[datetime] = None

@dataclass
class PlatformSpec:
    spec_id: str
    platform: str
    max_duration: float
    resolutions: list[tuple[int, int]]
    aspect_ratios: list[str]        # "16:9", "9:16", "1:1"
    fps_options: list[int]
    codecs: list[str]
    max_bitrate: int                # kbps
    max_file_size: int              # MB

@dataclass
class QualityCriterion:
    criterion_id: str
    stage_code: str
    name: str
    metric: str                     # formula key
    threshold: float
    weight: float
    mandatory: bool = True

@dataclass
class QualityCheckResult:
    check_id: str
    version_id: str
    criterion_id: str
    value: float
    passed: bool
    checked_at: datetime

@dataclass
class DeliveryPackage:
    delivery_id: str
    project_id: str
    version_id: str
    platform: str
    spec_valid: bool
    files: list[str]
    errors: list[str] = field(default_factory=list)
    status: str = "CREATED"