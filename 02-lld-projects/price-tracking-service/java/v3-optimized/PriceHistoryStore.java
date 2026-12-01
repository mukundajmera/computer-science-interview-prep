package v3_optimized;

import java.util.List;

public interface PriceHistoryStore {
    void addPriceTick(String productId, String merchantId, PriceRecord record);
    Integer getCurrentPrice(String productId, String merchantId);
    List<PriceRecord> getHistory(String productId, String merchantId);
}
