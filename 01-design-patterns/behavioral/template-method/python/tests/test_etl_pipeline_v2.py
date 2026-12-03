import importlib.util
from pathlib import Path
from typing import List

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


etl_v2 = load_module("etl_pipeline_v2", "python/v2-variant/etl_pipeline.py")


def test_pipeline_runs_steps_in_order_and_fires_cleanup_hook():
    sales = etl_v2.EcommerceSalesEtl()
    assert sales.run_pipeline("s3://sales/input.csv", "snowflake://analytics") is True
    assert sales.execution_log == [
        "Started for s3://sales/input.csv",
        "Extracted 3 records",
        "Transformed records",
        "Stored to snowflake://analytics",
        "Loaded to snowflake://analytics",
        "Cleanup hook executed",
    ]


def test_failed_validation_skips_load_and_cleanup():
    audit = etl_v2.StrictAuditLogEtl(fail_validation=True)
    assert audit.run_pipeline("log://audit", "sec://archive") is False
    assert "Validation failed" in audit.execution_log
    assert not any(line.startswith("Audited") for line in audit.execution_log)
    assert "Cleanup hook executed" not in audit.execution_log


def test_should_validate_hook_can_skip_validation():
    class SkipValidation(etl_v2.StrictAuditLogEtl):
        def should_validate(self) -> bool:
            return False

    pipeline = SkipValidation(fail_validation=True)
    assert pipeline.run_pipeline("log://a", "sec://b") is True
    assert "Validation failed" not in pipeline.execution_log


def test_default_validate_rejects_empty_data_and_on_failure_hook_runs():
    seen: List[str] = []

    class Empty(etl_v2.EtlPipeline):
        def extract(self, source: str) -> List[str]:
            return []

        def transform(self, data: List[str]) -> List[str]:
            return data

        def load(self, destination: str, data: List[str]) -> None:
            raise AssertionError("load must not run")

        def on_validation_failure(self, source: str) -> None:
            seen.append(source)

    assert Empty().run_pipeline("src://x", "dst://y") is False
    assert seen == ["src://x"]


def test_log_is_reset_on_each_run():
    sales = etl_v2.EcommerceSalesEtl()
    sales.run_pipeline("a", "b")
    sales.run_pipeline("c", "d")
    assert sales.execution_log[0] == "Started for c"
    assert sum(1 for line in sales.execution_log if line.startswith("Started")) == 1
