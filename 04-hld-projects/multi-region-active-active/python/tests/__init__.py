from pathlib import Path
import sys

_PYTHON_DIR = Path(__file__).resolve().parent.parent
for _source_dir in (_PYTHON_DIR / "src", _PYTHON_DIR / "v1-basic"):
    _source_str = str(_source_dir)
    if _source_str not in sys.path:
        sys.path.insert(0, _source_str)
