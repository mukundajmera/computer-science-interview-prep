import importlib.util
from pathlib import Path

import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


vehicles_v2 = load_module("parameterized_factory_v2", "python/v2-variant/parameterized_factory.py")


def test_parameterized_factory_builds_each_vehicle_type():
    factory = vehicles_v2.VehicleFactory()
    car = factory.create_vehicle(vehicles_v2.VehicleType.CAR, "Civic")
    bike = factory.create_vehicle(vehicles_v2.VehicleType.MOTORCYCLE, "Ducati")
    truck = factory.create_vehicle(vehicles_v2.VehicleType.TRUCK, "20")
    assert isinstance(car, vehicles_v2.Car) and car.vehicle_type == "Car: Civic"
    assert isinstance(bike, vehicles_v2.Motorcycle) and bike.wheels == 2
    assert isinstance(truck, vehicles_v2.Truck) and truck.vehicle_type == "Truck: 20 tons"
    assert car.wheels == 4


def test_truck_wheel_count_changes_above_ten_tons():
    factory = vehicles_v2.VehicleFactory()
    assert factory.create_truck(10).wheels == 6
    assert factory.create_truck(11).wheels == 18


def test_convenience_methods_match_the_parameterized_method():
    factory = vehicles_v2.VehicleFactory()
    via_param = factory.create_vehicle(vehicles_v2.VehicleType.CAR, "A")
    via_helper = factory.create_car("A")
    assert type(via_param) is type(via_helper)
    assert via_param.vehicle_type == via_helper.vehicle_type


def test_truck_config_must_be_an_integer_string():
    factory = vehicles_v2.VehicleFactory()
    with pytest.raises(ValueError):
        factory.create_vehicle(vehicles_v2.VehicleType.TRUCK, "heavy")


def test_unknown_vehicle_type_is_rejected():
    factory = vehicles_v2.VehicleFactory()
    with pytest.raises(ValueError, match="Unknown vehicle type"):
        factory.create_vehicle("boat", "x")


def test_start_and_stop_print_model_specific_text(capsys):
    factory = vehicles_v2.VehicleFactory()
    factory.create_car("Civic").start()
    factory.create_truck(5).stop()
    out = capsys.readouterr().out
    assert "Civic car engine started" in out
    assert "Truck stopped" in out
