package in.saharabazaar.erp.pos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Create-sale (checkout) payload (Blueprint §4.7, §11.1). */
public record CreateSaleRequest(
        @NotNull UUID storeId,
        @NotNull UUID terminalId,
        UUID shiftId,
        UUID customerId,
        @NotNull UUID transactionUuid,   // client-generated; idempotency key for replay
        @NotNull Long terminalSeq,
        String catalogVersion,
        boolean offlineOrigin,
        BigDecimal roundingAmount,
        @NotEmpty @Valid List<Line> lines,
        @NotEmpty @Valid List<Tender> tenders
) {
    public record Line(
            @NotNull UUID productId,
            String barcodeScanned,
            @NotNull UUID uomId,
            @NotNull @Positive BigDecimal qty,
            BigDecimal weight,
            @NotNull BigDecimal unitPrice,
            BigDecimal mrp,
            BigDecimal unitCost,
            BigDecimal discountAmount,
            UUID taxCodeId,
            BigDecimal taxAmount,
            boolean belowMarginFloor
    ) {}

    public record Tender(
            @NotNull String tenderType,
            @NotNull @Positive BigDecimal amount,
            String referenceNo,
            String provider,
            String idempotencyKey
    ) {}
}
