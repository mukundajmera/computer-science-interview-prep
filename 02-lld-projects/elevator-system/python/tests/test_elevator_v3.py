import importlib.util
import os
import threading

import pytest

_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))


def load(folder, alias):
    path = os.path.join(_ROOT, folder, "elevator.py")
    spec = importlib.util.spec_from_file_location(alias, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


m = load("v3-optimized", "elevator_v3_under_test")
Elevator, ElevatorSystem, Direction, DoorState = m.Elevator, m.ElevatorSystem, m.Direction, m.DoorState


def steps(e, n):
    for _ in range(n):
        e.move()


@pytest.fixture(autouse=True)
def reset_singleton():
    ElevatorSystem._instance = None
    yield
    ElevatorSystem._instance = None


def test_v3_arrival_opens_the_door_and_clears_the_request_in_the_same_move():
    e = Elevator(0)
    e.add_request(3)
    steps(e, 3)
    assert e.current_floor == 3
    assert e._requests == []
    assert e.door_state == DoorState.OPEN


def test_v3_idle_elevator_picks_the_nearest_request_first():
    e = Elevator(0)
    e.current_floor = 5
    e.add_request(9)
    e.add_request(4)
    e.move()
    assert e.direction == Direction.DOWN
    assert e.current_floor == 4


def test_v3_scan_keeps_going_up_before_reversing():
    e = Elevator(0)
    e.current_floor = 5
    e.direction = Direction.UP
    e.add_request(2)
    e.add_request(7)
    steps(e, 2)
    assert e.current_floor == 7
    assert e.direction == Direction.UP
    e.move()
    assert e.direction == Direction.DOWN
    assert e.current_floor == 6


def test_v3_scan_going_down_reverses_when_nothing_is_below():
    e = Elevator(0)
    e.current_floor = 5
    e.direction = Direction.DOWN
    e.add_request(8)
    e.move()
    assert e.direction == Direction.UP
    assert e.current_floor == 6


def test_v3_empty_elevator_goes_idle_on_move():
    e = Elevator(0)
    e.direction = Direction.UP
    e.move()
    assert e.direction == Direction.IDLE
    assert e.current_floor == 0


def test_v3_requests_are_sorted_and_deduplicated():
    e = Elevator(0)
    for f in (9, 2, 9, 5):
        e.add_request(f)
    assert e._requests == [2, 5, 9]


def test_v3_door_state_has_no_obstructed_value_and_no_sensor_api():
    # Pinned as current behavior: the v2 obstruction feature was dropped in v3.
    assert not hasattr(DoorState, "OBSTRUCTED")
    assert not hasattr(Elevator(0), "trigger_obstruction")


def test_v3_best_elevator_is_penalised_for_moving_away_from_the_request():
    s = ElevatorSystem(2, 20)
    e0, e1 = s.elevators[0], s.elevators[1]
    e0.current_floor = 5
    e0.direction = Direction.UP
    e1.current_floor = 10
    assert s.get_best_elevator(3, Direction.DOWN) is e1


def test_v3_best_elevator_prefers_the_closest_when_nobody_moves_away():
    s = ElevatorSystem(3, 20)
    s.elevators[0].current_floor = 15
    s.elevators[1].current_floor = 6
    s.elevators[2].current_floor = 0
    assert s.request_elevator(5, Direction.UP).id == 1


def test_v3_request_adds_the_floor_to_the_chosen_elevator():
    s = ElevatorSystem(2, 20)
    chosen = s.request_elevator(7, Direction.UP)
    assert 7 in chosen._requests


def test_v3_singleton_is_shared_across_threads():
    seen = []

    def make():
        seen.append(ElevatorSystem(4, 20))

    threads = [threading.Thread(target=make) for _ in range(8)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    assert len(set(id(x) for x in seen)) == 1


def test_v3_concurrent_requests_are_all_recorded():
    e = Elevator(0)

    def add(base):
        for f in range(base, base + 5):
            e.add_request(f)

    threads = [threading.Thread(target=add, args=(i * 5,)) for i in range(8)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    assert e._requests == list(range(40))
