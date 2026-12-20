package in.saharabazaar.erp.returns.dto;

import in.saharabazaar.erp.returns.SaleReturn;
import in.saharabazaar.erp.returns.SaleReturnLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class SaleReturnDtos {
    private SaleReturnDtos() {}

    public record CreateSaleReturnRequest(
            @NotNull UUID storeId,
            UUID originalSaleId,
            boolean exception,
            String reason,
            String refundTender,
            @NotEmpty @Valid List<Line> lines
    ) {
        public record Line(
                UUID originalLineId,
                @NotNull UUID productId,
                @NotNull UUID uomId,
                @NotNull @Positive BigDecimal qty,
                String condition,
                @NotNull String disposition,
                BigDecimal refundAmount,
                BigDecimal taxAmount
        ) {}
    }

    public record SaleReturnResponse(
            UUID id, String documentNo, UUID originalSaleId, String status,
            String refundTender, BigDecimal refundAmount, List<LineResponse> lines, Integer version) {

        public record LineResponse(UUID id, UUID productId, BigDecimal qty, String disposition,
                                   BigDecimal refundAmount) {}

        public static SaleReturnResponse from(SaleReturn r) {
            List<LineResponse> lines = r.getLines().stream().map(SaleReturnResponse::line).toList();
            return new SaleReturnResponse(r.getId(), r.getDocumentNo(), r.getOriginalSaleId(),
                    r.getStatus(), r.getRefundTender(), r.getRefundAmount(), lines, r.getVersion());
        }

        private static LineResponse line(SaleReturnLine l) {
            return new LineResponse(l.getId(), l.getProductId(), l.getQty(), l.getDisposition(), l.getRefundAmount());
        }
    }
}
