/**
 * Observer Pattern - v2 stock ticker tests without external test dependencies.
 */
import java.util.List;
import java.util.Map;

public class StockTickerV2Test {
    public static void main(String[] args) {
        notifiesAndDetaches();
        quoteCarriesPreviousPriceAndChange();
        duplicateAttachNotifiesOnce();
        movingAverageWindowAndInvalidSize();
        System.out.println("StockTickerV2Test: all passed");
    }

    private static void notifiesAndDetaches() {
        StockTicker ticker = new StockTicker();
        PortfolioDisplay portfolio = new PortfolioDisplay(Map.of("ORCL", 4));
        PriceAlert alert = new PriceAlert("ORCL", 120.0);
        ticker.attach(portfolio);
        ticker.attach(alert);
        ticker.updatePrice("ORCL", 125.50);
        check(Math.abs(portfolio.getTotalValue() - 502.0) < 0.01, "4 shares * 125.50 = 502.0");
        check(alert.getMessages().equals(List.of("ORCL crossed 120.00 at 125.50")), "alert message");
        ticker.detach(portfolio);
        ticker.updatePrice("ORCL", 130.0);
        check(Math.abs(portfolio.getLastPrices().get("ORCL") - 125.50) < 0.01, "detached portfolio keeps old price");
    }

    private static void quoteCarriesPreviousPriceAndChange() {
        StockTicker ticker = new StockTicker();
        StockQuote first = ticker.updatePrice("ORCL", 100.0);
        StockQuote second = ticker.updatePrice("ORCL", 104.0);
        check(first.getChange() == 0.0, "first quote has no change");
        check(second.getPreviousPrice() == 100.0, "previous price");
        check(second.getChange() == 4.0, "change is 4.0");
    }

    private static void duplicateAttachNotifiesOnce() {
        StockTicker ticker = new StockTicker();
        PriceAlert alert = new PriceAlert("ORCL", 120.0);
        ticker.attach(alert);
        ticker.attach(alert);
        ticker.updatePrice("ORCL", 119.0);
        ticker.updatePrice("ORCL", 121.0);
        check(alert.getMessages().equals(List.of("ORCL crossed 120.00 at 121.00")), "one message only");
    }

    private static void movingAverageWindowAndInvalidSize() {
        StockTicker ticker = new StockTicker();
        MovingAverageDisplay avg = new MovingAverageDisplay(2);
        ticker.attach(avg);
        ticker.updatePrice("ORCL", 10.0);
        ticker.updatePrice("ORCL", 20.0);
        ticker.updatePrice("ORCL", 40.0);
        check(avg.averageFor("ORCL") == 30.0, "average of last two prices is 30");
        check(avg.averageFor("MSFT") == 0.0, "unknown symbol averages to 0");
        boolean thrown = false;
        try {
            new MovingAverageDisplay(0);
        } catch (IllegalArgumentException expected) {
            thrown = true;
        }
        check(thrown, "window size 0 must be rejected");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
