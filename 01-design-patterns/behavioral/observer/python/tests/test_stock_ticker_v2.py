"""Observer pattern v2 tests: stock ticker."""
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

stock_ticker_v2 = load_module("stock_ticker_v2", "python/v2-variant/stock_ticker.py")


class TestStockTickerV2(unittest.TestCase):
    def test_stock_ticker_notifies_attached_observers(self):
        ticker = stock_ticker_v2.StockTicker()
        portfolio = stock_ticker_v2.PortfolioDisplay({"ORCL": 4, "MSFT": 2})
        alert = stock_ticker_v2.PriceAlert("ORCL", threshold=120.0)
        ticker.attach(portfolio)
        ticker.attach(alert)
        ticker.update_price("ORCL", 125.50)
        self.assertEqual(portfolio.last_prices["ORCL"], 125.50)
        # 4 shares * 125.50; MSFT has no quote yet so it adds 0.
        self.assertEqual(portfolio.total_value, 502.0)
        self.assertEqual(alert.messages, ["ORCL crossed 120.00 at 125.50"])

    def test_detached_observer_stops_receiving(self):
        ticker = stock_ticker_v2.StockTicker()
        portfolio = stock_ticker_v2.PortfolioDisplay({"ORCL": 1})
        ticker.attach(portfolio)
        ticker.update_price("ORCL", 100.0)
        ticker.detach(portfolio)
        ticker.update_price("ORCL", 110.0)
        self.assertEqual(portfolio.last_prices["ORCL"], 100.0)

    def test_quote_carries_previous_price_and_change(self):
        ticker = stock_ticker_v2.StockTicker()
        first = ticker.update_price("ORCL", 100.0)
        second = ticker.update_price("ORCL", 104.0)
        self.assertEqual(0.0, first.change)
        self.assertEqual(100.0, second.previous_price)
        self.assertEqual(4.0, second.change)

    def test_double_attach_notifies_once_and_alert_below_threshold_is_silent(self):
        ticker = stock_ticker_v2.StockTicker()
        alert = stock_ticker_v2.PriceAlert("ORCL", threshold=120.0)
        ticker.attach(alert)
        ticker.attach(alert)
        ticker.update_price("ORCL", 119.0)
        ticker.update_price("ORCL", 121.0)
        self.assertEqual(["ORCL crossed 120.00 at 121.00"], alert.messages)

    def test_moving_average_window_and_invalid_size(self):
        ticker = stock_ticker_v2.StockTicker()
        avg = stock_ticker_v2.MovingAverageDisplay(window_size=2)
        ticker.attach(avg)
        for price in (10.0, 20.0, 40.0):
            ticker.update_price("ORCL", price)
        # Only the last two prices count: (20 + 40) / 2.
        self.assertEqual(30.0, avg.average_for("ORCL"))
        self.assertEqual(0.0, avg.average_for("MSFT"))
        with self.assertRaises(ValueError):
            stock_ticker_v2.MovingAverageDisplay(window_size=0)


if __name__ == "__main__":
    unittest.main()
