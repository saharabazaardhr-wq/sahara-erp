package in.saharabazaar.erp.receiving.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Create-GRN payload (Blueprint §4.5). */
public record CreateGoodsReceiptRequest(
        UUID poId,
        @NotNull UUID supplierId,
        UUID receiveStoreId,
        UUID receiveWarehouseId,
        boolean blind,
        String notes,
        @NotEmpty @Valid List<Line> lines
) {
    public record Line(
            UUID poLineId,
            @NotNull UUID productId,
            @NotNull UUID uomId,
            BigDecimal receivedQty,
            BigDecimal acceptedQty,
            BigDecimal rejectedQty,
            BigDecimal shortQty,
            BigDecimal excessQty,
            String batchNo,
            LocalDate mfgDate,
            LocalDate expiryDate,
            BigDecimal receivedTemp,
            BigDecimal unitRate,
            String rejectReason
    ) {}
}
