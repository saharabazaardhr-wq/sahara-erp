package in.saharabazaar.erp.inventory;

import in.saharabazaar.erp.inventory.dto.AvailabilityResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Inventory operations. All stock change goes through the append-only
 * movement ledger (§8.4); the DB trigger updates the balance projection.
 */
@Service
public class InventoryService {

    private final StockMovementRepository movements;

    public InventoryService(StockMovementRepository movements) {
        this.movements = movements;
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(UUID companyId, UUID productId, UUID storeId) {
        var p = movements.availability(companyId, productId, storeId);
        BigDecimal onHand = p == null || p.getOnHand() == null ? BigDecimal.ZERO : p.getOnHand();
        BigDecimal reserved = p == null || p.getReserved() == null ? BigDecimal.ZERO : p.getReserved();
        BigDecimal ats = p == null || p.getAvailableToSell() == null ? BigDecimal.ZERO : p.getAvailableToSell();
        return new AvailabilityResponse(productId, storeId, onHand, reserved, ats);
    }

    /** Post a goods-receipt into stock (accepted qty → positive movement). */
    @Transactional
    public StockMovement postReceipt(UUID companyId, UUID storeId, UUID warehouseId, UUID locationId,
                                     UUID productId, BigDecimal qty, UUID uomId, BigDecimal unitCost,
                                     String batchNo, LocalDate expiryDate, StockStatus status,
                                     UUID grnId, UUID grnLineId, UUID postedBy, UUID correlationId) {
        if (qty == null || qty.signum() <= 0) {
            throw new IllegalArgumentException("Receipt quantity must be positive");
        }
        StockMovement m = new StockMovement();
        m.setCompanyId(companyId);
        m.setStoreId(storeId);
        m.setWarehouseId(warehouseId);
        m.setLocationId(locationId);
        m.setProductId(productId);
        m.setQty(qty);                      // positive = into stock
        m.setUomId(uomId);
        m.setUnitCost(unitCost);
        m.setBatchNo(batchNo);
        m.setExpiryDate(expiryDate);
        m.setStockStatus(status != null ? status : StockStatus.SELLABLE);
        m.setMovementType("RECEIPT");
        m.setSourceType("GRN");
        m.setSourceId(grnId);
        m.setSourceLineId(grnLineId);
        m.setBusinessDate(LocalDate.now());
        m.setPostedBy(postedBy);
        m.setCorrelationId(correlationId);
        return movements.save(m);
    }

    /** Generic ledger post (sales, transfers, adjustments). qty is signed. */
    @Transactional
    public StockMovement post(StockMovement movement) {
        if (movement.getQty() == null || movement.getQty().signum() == 0) {
            throw new IllegalArgumentException("Movement quantity must be non-zero");
        }
        return movements.save(movement);
    }
}
