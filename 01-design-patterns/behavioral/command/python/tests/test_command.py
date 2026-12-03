"""Command pattern tests backed by the example source files."""
import importlib.util
from pathlib import Path
import unittest


PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, relative_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / relative_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


command_v1 = load_module("command_v1", "python/v1-basic/command_demo.py")


class TestRemoteControl(unittest.TestCase):
    def test_press_on_turns_light_on(self):
        """Pressing a slot's on button runs the assigned command."""
        light = command_v1.Light("Living Room")
        remote = command_v1.RemoteControl(1)
        remote.set_command(0, command_v1.LightOnCommand(light), command_v1.LightOffCommand(light))

        remote.press_on(0)
        self.assertTrue(light.on)

    def test_press_off_turns_light_off(self):
        """Pressing a slot's off button runs the off command."""
        light = command_v1.Light("Kitchen")
        remote = command_v1.RemoteControl(1)
        remote.set_command(0, command_v1.LightOnCommand(light), command_v1.LightOffCommand(light))

        remote.press_on(0)
        remote.press_off(0)
        self.assertFalse(light.on)

    def test_undo_reverses_the_last_press(self):
        """Undo pops the last pressed command and reverses it."""
        light = command_v1.Light("Hall")
        remote = command_v1.RemoteControl(1)
        remote.set_command(0, command_v1.LightOnCommand(light), command_v1.LightOffCommand(light))

        remote.press_on(0)
        remote.press_undo()
        self.assertFalse(light.on)

    def test_unset_slot_is_a_noop(self):
        """Unset slots hold a NoCommand, so pressing them changes nothing."""
        light = command_v1.Light("Porch")
        remote = command_v1.RemoteControl(2)
        remote.set_command(0, command_v1.LightOnCommand(light), command_v1.LightOffCommand(light))

        # Slot 1 was never assigned; pressing it and undoing it must not throw
        # or disturb the light.
        remote.press_on(1)
        remote.press_off(1)
        remote.press_undo()
        self.assertFalse(light.on)


if __name__ == "__main__":
    unittest.main()
