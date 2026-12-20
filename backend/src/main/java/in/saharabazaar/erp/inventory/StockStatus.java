package in.saharabazaar.erp.inventory;

/** Mirrors the PostgreSQL named enum inv.stock_status (labels must match). */
public enum StockStatus {
    SELLABLE,
    RESERVED,
    QUARANTINE,
    DAMAGED,
    EXPIRED,
    IN_TRANSIT,
    NON_SELLABLE
}
