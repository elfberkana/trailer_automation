# Алгоритм 5: Проверка платформенных спецификаций и сборка пакета доставки

from .models import TrailerVersion, PlatformSpec, DeliveryPackage
from uuid import uuid4

def parse_ratio(s: str) -> float:
    w, h = s.split(":")
    return int(w) / int(h)

def validate_platform(version: TrailerVersion, spec: PlatformSpec) -> tuple[bool, list[str]]:
    errors = []
    sp = version.specs

    if sp["duration"] > spec.max_duration:
        errors.append(f"duration {sp['duration']} > {spec.max_duration}")

    res = (sp["width"], sp["height"])
    if res not in [tuple(r) for r in spec.resolutions]:
        errors.append(f"resolution {res} not allowed")

    ratio = sp["width"] / sp["height"]
    if not any(abs(ratio - parse_ratio(r)) < 1e-3 for r in spec.aspect_ratios):
        errors.append(f"aspect ratio {ratio:.4f} not allowed")

    if sp["codec"] not in spec.codecs:
        errors.append(f"codec {sp['codec']} not allowed")

    if sp["bitrate"] > spec.max_bitrate:
        errors.append(f"bitrate {sp['bitrate']} > {spec.max_bitrate}")

    if sp["file_size"] > spec.max_file_size:
        errors.append(f"file_size {sp['file_size']} > {spec.max_file_size}")

    return (len(errors) == 0, errors)

def build_delivery_packages(
    version: TrailerVersion,
    specs_by_platform: dict[str, PlatformSpec],
    files: list[str],
) -> list[DeliveryPackage]:
    packages = []
    for platform, spec in specs_by_platform.items():
        ok, errors = validate_platform(version, spec)
        packages.append(DeliveryPackage(
            delivery_id=str(uuid4()),
            project_id=version.project_id,
            version_id=version.version_id,
            platform=platform,
            spec_valid=ok,
            files=files,
            errors=errors,
            status="READY" if ok else "INVALID",
        ))
    return packages