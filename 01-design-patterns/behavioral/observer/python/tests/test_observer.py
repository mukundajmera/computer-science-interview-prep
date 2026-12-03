"""Observer pattern v1 tests: weather station."""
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

observer_v1 = load_module("observer_v1", "python/v1-basic/observer_demo.py")


class Recorder(observer_v1.Observer):
    def __init__(self):
        self.readings = []

    def update(self, temperature, humidity, pressure):
        self.readings.append((temperature, humidity, pressure))


class TestObserverV1(unittest.TestCase):
    def test_attached_observers_receive_measurements(self):
        station = observer_v1.WeatherStation()
        first, second = Recorder(), Recorder()
        station.attach(first)
        station.attach(second)
        station.set_measurements(70.0, 40.0, 30.1)
        self.assertEqual([(70.0, 40.0, 30.1)], first.readings)
        self.assertEqual(first.readings, second.readings)

    def test_detached_observer_stops_receiving(self):
        station = observer_v1.WeatherStation()
        rec = Recorder()
        station.attach(rec)
        station.set_measurements(1.0, 2.0, 3.0)
        station.detach(rec)
        station.set_measurements(4.0, 5.0, 6.0)
        self.assertEqual([(1.0, 2.0, 3.0)], rec.readings)

    def test_detach_unknown_observer_raises(self):
        station = observer_v1.WeatherStation()
        with self.assertRaises(ValueError):
            station.detach(Recorder())


if __name__ == "__main__":
    unittest.main()
