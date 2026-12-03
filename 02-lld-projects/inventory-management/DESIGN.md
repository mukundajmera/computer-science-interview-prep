# Inventory Management — Design

## Mermaid Class Diagram

```mermaid
classDiagram
    class InventoryManager {
      -Map~String,Warehouse~ warehouses
      +add_warehouse(id)
      +add_stock(warehouseId, productId, qty)
      +remove_stock(warehouseId, productId, qty)
      +transfer_stock(fromId, toId, productId, qty)
      +check_availability(productId, qty)
      +register_low_stock_alert(warehouseId, productId, threshold, listener)
    }

    class Warehouse {
      -String id
      -Map~String,int~ stock
      -Map~String,List~AlertConfig~~ alerts
      +add_stock(productId, qty)
      +remove_stock(productId, qty)
      +get_stock(productId)
      +register_alert(productId, config)
    }

    class AlertConfig {
      +int threshold
      +AlertListener listener
    }

    class AlertListener {
      <<interface>>
      +on_low_stock(warehouseId, productId, currentQty)
    }

    InventoryManager --> Warehouse
    Warehouse --> AlertConfig
    AlertConfig --> AlertListener
```

## Data Model

- `warehouses: Map<String, Warehouse>`
- `Warehouse.stock: Map<String, int>` where key is `product_id`
- `Warehouse.alerts: Map<String, List<AlertConfig>>` keyed by `product_id`

### Worked numbers (illustrative)

Warehouse `W1` holds 5 units of `SKU-1` and has an alert with threshold 3. `remove_stock("SKU-1", 2)` leaves 3. The check is `qty < threshold`, so 3 does not fire. A second removal of 1 leaves 2, and the listener is called with 2. Adding 1 unit afterwards leaves 3 and does not fire. Adding nothing else and removing another unit fires again with 1, so the alert fires on every mutation while the level stays below the threshold, not only when it crosses.

### Components and failure handling

`InventoryManager` only looks up warehouses and orchestrates. `Warehouse` owns the stock map and the alert list. The listener is called inside the mutation, so a slow or failing listener delays or breaks that mutation in all three Python versions. A real system would hand the event to a queue.

A remove that would go below zero returns `False` and changes nothing. A transfer removes from the source first, and if that fails it returns `False` before touching the destination.

## API Contracts

### `add_stock`
- Validates positive quantity.
- Increments stock.
- Re-evaluates low-stock alert conditions.

### `remove_stock`
- Validates positive quantity.
- Rejects if stock would go negative.
- Re-evaluates low-stock alert conditions.

### `transfer_stock`
- Validates both warehouses and positive quantity.
- Source decrement and destination increment are applied atomically in-process.

### `check_availability`
- Returns warehouse IDs where `stock >= required_quantity`.

### `register_low_stock_alert`
- Adds `(threshold, listener)` mapping for a product within a warehouse.

## Concurrency (v3)

- Each `Warehouse` has an internal lock for stock + alert maps.
- `InventoryManager.transfer_stock` acquires two warehouse locks by sorted warehouse ID.
- No network/distributed lock in baseline; single-process semantics only.

### Why sorted lock order

Take transfers `W2 -> W1` and `W1 -> W2` running together. If each thread locked its source first, thread A would hold `W2` and wait for `W1` while thread B held `W1` and waited for `W2`. Sorting by warehouse id makes both threads lock `W1` and then `W2`, so one waits and no cycle forms. The Python code does this with `sorted([source, destination], key=lambda w: w.id)` and the Java code with `compareTo` on the ids.

Inside the two locks the transfer uses `_remove_stock_nolock` and `_add_stock_nolock`, so the locks are not taken a second time. The Python lock is an `RLock`. Alert callbacks also run while the locks are held, so a listener that calls back into the manager can stall other threads.

### Single-process limit

A second process would not share these locks. Distributed use needs a database transaction or a per-warehouse owner, which the unit leaves out of scope.

## Complexity

- `add_stock` / `remove_stock`: O(1) average
- `transfer_stock`: O(1) average
- `check_availability`: O(W), where W is number of warehouses
