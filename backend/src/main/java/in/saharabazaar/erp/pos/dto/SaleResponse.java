package in.saharabazaar.erp.pos.dto;

import in.saharabazaar.erp.pos.Sale;
import in.saharabazaar.erp.pos.SaleLine;
import in.saharabazaar.erp.pos.SaleTender;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SaleResponse(
        UUID id,
        String invoiceNo,
        UUID storeId,
        UUID terminalId,
        UUID cashierId,
        UUID customerId,
        UUID transactionUuid,
        BigDecimal grossAmount,
        BigDecimal discountAmount,
        BigDecimal taxAmount,
        BigDecimal netAmount,
        BigDecimal payableAmount,
        String status,
        boolean inventoryPosted,
        List<LineResponse> lines,
        List<TenderResponse> tenders
) {
    public record LineResponse(int lineNo, UUID productId, BigDecimal qty, BigDecimal unitPrice,
                               BigDecimal discountAmount, BigDecimal taxAmount, BigDecimal lineNet) {}
    public record TenderResponse(String tenderType, BigDecimal amount, String referenceNo) {}

    public static SaleResponse from(Sale s) {
        List<LineResponse> lines = s.getLines().stream()
                .sorted((a, b) -> Integer.compare(a.getLineNo(), b.getLineNo()))
                .map(SaleResponse::line).toList();
        List<TenderResponse> tenders = s.getTenders().stream().map(SaleResponse::tender).toList();
        return new SaleResponse(s.getId(), s.getInvoiceNo(), s.getStoreId(), s.getTerminalId(),
                s.getCashierId(), s.getCustomerId(), s.getTransactionUuid(),
                s.getGrossAmount(), s.getDiscountAmount(), s.getTaxAmount(), s.getNetAmount(),
                s.getPayableAmount(), s.getStatus(), s.isInventoryPosted(), lines, tenders);
    }

    private static LineResponse line(SaleLine l) {
        return new LineResponse(l.getLineNo(), l.getProductId(), l.getQty(), l.getUnitPrice(),
                l.getDiscountAmount(), l.getTaxAmount(), l.getLineNet());
    }
    private static TenderResponse tender(SaleTender t) {
        return new TenderResponse(t.getTenderType(), t.getAmount(), t.getReferenceNo());
    }
}
