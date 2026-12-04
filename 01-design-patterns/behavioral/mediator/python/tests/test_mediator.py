import os
import sys
from pathlib import Path
import importlib.util
import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


med_v1 = load_module("med_v1", "python/v1-basic/mediator_demo.py")


class RecordingUser(med_v1.User):
    def __init__(self, mediator, name):
        super().__init__(mediator, name)
        self.received = []

    def send(self, message: str) -> None:
        self._mediator.send_message(message, self)

    def receive(self, message: str, from_user: str) -> None:
        self.received.append((from_user, message))


def test_user_broadcasts_to_others():
    room = med_v1.ChatRoom()
    u1 = RecordingUser(room, "User1")
    u2 = RecordingUser(room, "User2")
    room.add_user(u1)
    room.add_user(u2)

    u1.send("Hello world")
    assert len(u2.received) == 1
    assert u2.received[0] == ("User1", "Hello world")


def test_sender_does_not_receive_own_message():
    room = med_v1.ChatRoom()
    u1 = RecordingUser(room, "User1")
    u2 = RecordingUser(room, "User2")
    room.add_user(u1)
    room.add_user(u2)

    u1.send("Ping")
    assert len(u1.received) == 0


def test_chat_room_multiple_users():
    room = med_v1.ChatRoom()
    alice = RecordingUser(room, "Alice")
    bob = RecordingUser(room, "Bob")
    charlie = RecordingUser(room, "Charlie")

    room.add_user(alice)
    room.add_user(bob)
    room.add_user(charlie)

    alice.send("Team meeting at 10")
    assert len(bob.received) == 1
    assert len(charlie.received) == 1
    assert bob.received[0] == ("Alice", "Team meeting at 10")
    assert charlie.received[0] == ("Alice", "Team meeting at 10")
