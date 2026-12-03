import unittest
import sys
import os
import threading

sys.path.append(os.path.join(os.path.dirname(__file__), '..'))

def get_module(version, module_name):
    import importlib.util
    dir_path = os.path.join(os.path.dirname(__file__), '..', version)
    file_path = os.path.join(dir_path, f'{module_name}.py')
    spec = importlib.util.spec_from_file_location(module_name, file_path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[module_name] = module
    spec.loader.exec_module(module)
    return module

class TestEventBus(unittest.TestCase):

    def test_v1_basic(self):
        event_bus_mod = get_module("v1-basic", "in_memory_event_bus")
        EventBus = getattr(event_bus_mod, "InMemoryEventBus", None)
        if EventBus is None:
             EventBus = getattr(event_bus_mod, "EventBus", None)
        if EventBus is None:
             self.skipTest("No eventbus found")
        bus = EventBus()
        bus.create_topic("test")
        events = []
        if hasattr(bus, "subscribe_push"):
             bus.subscribe_push("test", lambda e: events.append(e), 10, "BLOCK")
        else:
             bus.subscribe("test", lambda e: events.append(e), 10, "BLOCK")
        bus.publish("test", "hello")
        
        import time
        time.sleep(0.1)
        self.assertEqual(events, ["hello"])
        bus.unsubscribe_all()

if __name__ == '__main__':
    unittest.main()
