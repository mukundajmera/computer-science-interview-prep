"""Demo entry point for job-scheduler (v2-extended)."""

from fixed_interval_trigger import FixedIntervalTrigger
from job_scheduler import JobScheduler
from one_time_trigger import OneTimeTrigger


def main() -> None:
    scheduler = JobScheduler(max_workers=2)
    results = []

    scheduler.schedule(
        "low-prio",
        lambda: results.append("low"),
        OneTimeTrigger(100),
        priority=1,
    )
    scheduler.schedule(
        "high-prio",
        lambda: results.append("high"),
        OneTimeTrigger(100),
        priority=10,
    )
    scheduler.schedule(
        "heartbeat",
        lambda: results.append("tick"),
        FixedIntervalTrigger(start_at_ms=100, interval_ms=50),
        priority=5,
    )

    scheduler.run_due(100)
    scheduler.run_due(150)
    print("Executed:", results)
    print(scheduler.describe())
    scheduler.stop()


if __name__ == "__main__":
    main()
