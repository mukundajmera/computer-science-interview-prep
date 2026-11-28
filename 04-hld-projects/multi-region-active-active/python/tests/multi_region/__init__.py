from pathlib import Path

if __name__ == "multi_region":
    _SRC_PKG = str(Path(__file__).resolve().parents[2] / "src" / "multi_region")
    if _SRC_PKG not in __path__:
        __path__.append(_SRC_PKG)
