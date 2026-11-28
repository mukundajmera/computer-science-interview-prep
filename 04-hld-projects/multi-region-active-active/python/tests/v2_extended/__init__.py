from pathlib import Path
import sys

# Mirror tests/__init__.py for the v2 sources: put python/v2-extended on
# sys.path so `v2_extended.multi_region...` imports resolve.
_V2_SOURCE = str(Path(__file__).resolve().parents[2] / "v2-extended")
if _V2_SOURCE not in sys.path:
    sys.path.insert(0, _V2_SOURCE)
