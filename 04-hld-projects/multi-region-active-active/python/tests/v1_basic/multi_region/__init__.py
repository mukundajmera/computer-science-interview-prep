from pathlib import Path

if __name__ == "v1_basic.multi_region":
    _V1_PKG = str(
        Path(__file__).resolve().parents[3] / "v1-basic" / "v1_basic" / "multi_region"
    )
    if _V1_PKG not in __path__:
        __path__.append(_V1_PKG)
