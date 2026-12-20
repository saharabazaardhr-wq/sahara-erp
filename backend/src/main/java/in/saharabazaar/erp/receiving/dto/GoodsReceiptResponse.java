package in.saharabazaar.erp.receiving.dto;

import in.saharabazaar.erp.receiving.GoodsReceipt;
import in.saharabazaar.erp.receiving.GoodsReceiptLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record GoodsReceiptResponse(
        UUID id,
        String documentNo,
        LocalDate documentDate,
        UUID poId,
        UUID supplierId,
        UUID receiveStoreId,
        UUID receiveWarehouseId,
        boolean blind,
        String status,
        Instant postedAt,
        Integer version,
        List<LineResponse> lines
) {
    public record LineResponse(
            UUID id, int lineNo, UUID productId, UUID uomId,
            BigDecimal receivedQty, BigDecimal acceptedQty, BigDecimal rejectedQty,
            String batchNo, LocalDate expiryDate) {}

    public static GoodsReceiptResponse from(GoodsReceipt g) {
        List<LineResponse> lines = g.getLines().stream()
                .sorted((a, b) -> Integer.compare(a.getLineNo(), b.getLineNo()))
                .map(GoodsReceiptResponse::line)
                .toList();
        return new GoodsReceiptResponse(
                g.getId(), g.getDocumentNo(), g.getDocumentDate(), g.getPoId(), g.getSupplierId(),
                g.getReceiveStoreId(), g.getReceiveWarehouseId(), g.isBlind(), g.getStatus(),
                g.getPostedAt(), g.getVersion(), lines);
    }

    private static LineResponse line(GoodsReceiptLine l) {
        return new LineResponse(l.getId(), l.getLineNo(), l.getProductId(), l.getUomId(),
                l.getReceivedQty(), l.getAcceptedQty(), l.getRejectedQty(),
                l.getBatchNo(), l.getExpiryDate());
    }
}
