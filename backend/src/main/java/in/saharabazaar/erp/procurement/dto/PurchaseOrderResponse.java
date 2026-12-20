package in.saharabazaar.erp.procurement.dto;

import in.saharabazaar.erp.procurement.PurchaseOrder;
import in.saharabazaar.erp.procurement.PurchaseOrderLine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse(
        UUID id,
        String documentNo,
        LocalDate documentDate,
        UUID supplierId,
        String purchaseMode,
        UUID deliveryStoreId,
        UUID deliveryWarehouseId,
        LocalDate expectedDeliveryDate,
        String currency,
        BigDecimal freightTotal,
        String status,
        Integer version,
        List<LineResponse> lines
) {
    public record LineResponse(
            UUID id, int lineNo, UUID productId, UUID uomId,
            BigDecimal orderedQty, BigDecimal receivedQty, BigDecimal unitRate,
            BigDecimal discountPercent, BigDecimal lineTotal) {}

    public static PurchaseOrderResponse from(PurchaseOrder po) {
        List<LineResponse> lines = po.getLines().stream()
                .sorted((a, b) -> Integer.compare(a.getLineNo(), b.getLineNo()))
                .map(PurchaseOrderResponse::line)
                .toList();
        return new PurchaseOrderResponse(
                po.getId(), po.getDocumentNo(), po.getDocumentDate(), po.getSupplierId(),
                po.getPurchaseMode(), po.getDeliveryStoreId(), po.getDeliveryWarehouseId(),
                po.getExpectedDeliveryDate(), po.getCurrency(), po.getFreightTotal(),
                po.getStatus(), po.getVersion(), lines);
    }

    private static LineResponse line(PurchaseOrderLine l) {
        return new LineResponse(l.getId(), l.getLineNo(), l.getProductId(), l.getUomId(),
                l.getOrderedQty(), l.getReceivedQty(), l.getUnitRate(),
                l.getDiscountPercent(), l.getLineTotal());
    }
}
