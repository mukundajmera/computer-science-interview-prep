from pathlib import Path
import sys

# Mirror tests/v2_extended/__init__.py for the v3 sources: put
# python/v3-optimized on sys.path so `v3_optimized.multi_region...`
# imports resolve.
_V3_SOURCE = str(Path(__file__).resolve().parents[2] / "v3-optimized")
if _V3_SOURCE not in sys.path:
    sys.path.insert(0, _V3_SOURCE)
# The v3 package imports the v2 one, so v2's source dir must resolve too.
_V2_SOURCE = str(Path(__file__).resolve().parents[2] / "v2-extended")
if _V2_SOURCE not in sys.path:
    sys.path.insert(0, _V2_SOURCE)
