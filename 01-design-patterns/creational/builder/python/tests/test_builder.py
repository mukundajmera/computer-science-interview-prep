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


builder_v1 = load_module("builder_v1", "python/v1-basic/builder.py")


def test_pizza_builder_constructs_pizza():
    pizza = (
        builder_v1.Pizza.Builder("large")
        .crust("thin")
        .sauce("bbq")
        .add_topping("mushrooms")
        .add_topping("olives")
        .extra_cheese()
        .gluten_free()
        .build()
    )

    assert pizza.size == "large"
    assert pizza.crust == "thin"
    assert pizza.sauce == "bbq"
    assert "mushrooms" in pizza.toppings
    assert "olives" in pizza.toppings
    assert pizza.extra_cheese is True
    assert pizza.gluten_free is True


def test_pizza_builder_requires_size():
    with pytest.raises(ValueError):
        builder_v1.Pizza.Builder("").build()


def test_computer_builder_validates_ram_and_http_request():
    with pytest.raises(ValueError):
        builder_v1.Computer.Builder("Intel i3", 2).build()

    comp = builder_v1.Computer.Builder("Intel i7", 16).storage(512).gpu("RTX 4080").no_bluetooth().no_wifi().build()
    assert comp.ram == 16
    assert comp.bluetooth is False

    req = builder_v1.HttpRequest("https://example.com/api").post().with_header("Auth", "secret").build()
    assert req.method == "POST"
    assert req.headers.get("Auth") == "secret"
