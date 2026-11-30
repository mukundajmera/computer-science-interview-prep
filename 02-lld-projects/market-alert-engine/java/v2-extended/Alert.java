/**
 * A fired alert, recorded by the v2 engine.
 */
public class Alert {
    private final String alertId;
    private final String ruleId;
    private final String symbol;
    private final AlertType alertType;
    private final double price;
    private final int volume;
    private final long timestamp;

    public Alert(String alertId, String ruleId, String symbol, AlertType alertType,
                 double price, int volume, long timestamp) {
        this.alertId = alertId;
        this.ruleId = ruleId;
        this.symbol = symbol;
        this.alertType = alertType;
        this.price = price;
        this.volume = volume;
        this.timestamp = timestamp;
    }

    public String getAlertId() { return alertId; }
    public String getRuleId() { return ruleId; }
    public String getSymbol() { return symbol; }
    public AlertType getAlertType() { return alertType; }
    public double getPrice() { return price; }
    public int getVolume() { return volume; }
    public long getTimestamp() { return timestamp; }

    public String message() {
        return "[" + alertType + "] " + symbol + " price=" + price
                + " volume=" + volume + " at " + timestamp;
    }
}
