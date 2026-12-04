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


m = load("v2-extended", "elevator_v2_under_test")
Elevator, ElevatorSystem, Direction, DoorState = m.Elevator, m.ElevatorSystem, m.Direction, m.DoorState


def steps(e, n):
    for _ in range(n):
        e.move()


@pytest.fixture(autouse=True)
def reset_singleton():
    ElevatorSystem._instance = None
    yield
    ElevatorSystem._instance = None


def test_v2_starts_idle_at_floor_zero_with_closed_doors():
    e = Elevator(0)
    assert isinstance(e._state, m.IdleState)
    assert e.current_floor == 0
    assert e.direction == Direction.IDLE
    assert e.door_state == DoorState.CLOSED


def test_v2_request_moves_idle_elevator_to_moving_state():
    e = Elevator(0)
    e.add_request(3)
    assert isinstance(e._state, m.MovingState)
    assert e._requests == [3]
    e.move()
    assert e.current_floor == 1
    assert e.direction == Direction.UP


def test_v2_requests_are_sorted_and_deduplicated():
    e = Elevator(0)
    e.add_request(7)
    e.add_request(3)
    e.add_request(7)
    assert e._requests == [3, 7]


def test_v2_arrival_then_one_more_move_opens_the_door_and_goes_idle():
    e = Elevator(0)
    e.add_request(3)
    steps(e, 3)
    assert e.current_floor == 3
    assert isinstance(e._state, m.StoppedState)
    assert e._requests == [3]
    e.move()
    assert e._requests == []
    assert e.door_state == DoorState.OPEN
    assert isinstance(e._state, m.IdleState)
    assert e.direction == Direction.IDLE


def test_v2_stopped_elevator_with_more_requests_goes_back_to_moving():
    e = Elevator(0)
    e.add_request(1)
    e.add_request(4)
    steps(e, 2)
    assert isinstance(e._state, m.MovingState)
    assert e._requests == [4]
    assert e.current_floor == 1
    steps(e, 4)
    assert e.current_floor == 4


def test_v2_obstructed_door_blocks_movement_until_cleared():
    e = Elevator(0)
    e.add_request(3)
    e.trigger_obstruction()
    steps(e, 5)
    assert e.current_floor == 0
    assert e.door_state == DoorState.OBSTRUCTED
    e.clear_obstruction()
    assert e.door_state == DoorState.OPEN
    e.move()
    assert e.current_floor == 1
    assert e.door_state == DoorState.CLOSED


def test_v2_open_door_closes_automatically_before_the_next_move():
    e = Elevator(0)
    e.open_door()
    e.add_request(2)
    e.move()
    assert e.door_state == DoorState.CLOSED


def test_v2_request_for_current_floor_stops_without_moving():
    # Pinned as current behavior: the floor is queued, the elevator stays put and stops on the first move.
    e = Elevator(0)
    e.add_request(0)
    e.move()
    assert e.current_floor == 0
    assert isinstance(e._state, m.StoppedState)


def test_v2_moving_state_with_no_requests_falls_back_to_idle():
    e = Elevator(0)
    e.set_state(m.MovingState())
    e.direction = Direction.UP
    e.move()
    assert isinstance(e._state, m.IdleState)
    assert e.direction == Direction.IDLE


def test_v2_system_sends_the_nearest_elevator():
    s = ElevatorSystem(3, 10)
    s.elevators[0].current_floor = 9
    s.elevators[1].current_floor = 4
    s.elevators[2].current_floor = 0
    assert s.request_elevator(5).id == 1


def test_v2_system_is_a_singleton_and_step_moves_every_elevator():
    a = ElevatorSystem(2, 10)
    b = ElevatorSystem(5, 50)
    assert a is b
    assert len(b.elevators) == 2
    a.elevators[0].add_request(2)
    a.elevators[1].add_request(1)
    a.step()
    assert a.elevators[0].current_floor == 1
    assert a.elevators[1].current_floor == 1
