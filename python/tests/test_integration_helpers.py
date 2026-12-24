import json
import pathlib
import pytest

REPO_ROOT = pathlib.Path(__file__).resolve().parents[2]
CONTRACTS = REPO_ROOT / "contracts"


@pytest.mark.skipif(not CONTRACTS.exists(), reason="contracts/ not present")
def test_contracts_are_valid_json():
    for p in CONTRACTS.glob("*.schema.json"):
        with p.open(encoding="utf-8") as f:
            json.load(f)