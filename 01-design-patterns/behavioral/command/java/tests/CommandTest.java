/**
 * Command Pattern - Unit Tests (v1 basic: remote control)
 */

import java.util.*;

public class CommandTest {

    public static void main(String[] args) {
        CommandTest test = new CommandTest();
        test.pressOnTurnsLightOn();
        test.pressOffTurnsLightOff();
        test.undoReversesLastPress();
        test.unsetSlotIsANoop();
        System.out.println("All tests passed.");
    }

    private void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private void pressOnTurnsLightOn() {
        Light light = new Light("Living Room");
        RemoteControl remote = new RemoteControl(1);
        remote.setCommand(0, new LightOnCommand(light), new LightOffCommand(light));

        remote.pressOnButton(0);
        assertEquals(true, light.isOn());
    }

    private void pressOffTurnsLightOff() {
        Light light = new Light("Kitchen");
        RemoteControl remote = new RemoteControl(1);
        remote.setCommand(0, new LightOnCommand(light), new LightOffCommand(light));

        remote.pressOnButton(0);
        remote.pressOffButton(0);
        assertEquals(false, light.isOn());
    }

    private void undoReversesLastPress() {
        Light light = new Light("Hall");
        RemoteControl remote = new RemoteControl(1);
        remote.setCommand(0, new LightOnCommand(light), new LightOffCommand(light));

        remote.pressOnButton(0);
        remote.pressUndo();
        assertEquals(false, light.isOn());
    }

    private void unsetSlotIsANoop() {
        Light light = new Light("Porch");
        RemoteControl remote = new RemoteControl(2);
        remote.setCommand(0, new LightOnCommand(light), new LightOffCommand(light));

        // Slot 1 was never assigned; pressing it and undoing it must not throw
        // or disturb the light.
        remote.pressOnButton(1);
        remote.pressOffButton(1);
        remote.pressUndo();
        assertEquals(false, light.isOn());
    }
}
