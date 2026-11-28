from pathlib import Path

if __name__ == "v2_extended.multi_region":
    _V2_PKG = str(
        Path(__file__).resolve().parents[3] / "v2-extended" / "v2_extended" / "multi_region"
    )
    if _V2_PKG not in __path__:
        __path__.append(_V2_PKG)
