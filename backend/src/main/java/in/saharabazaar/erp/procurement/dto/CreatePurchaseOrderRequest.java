package in.saharabazaar.erp.procurement.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Create-PO payload (Blueprint §4.4 / §9 example). */
public record CreatePurchaseOrderRequest(
        @NotNull UUID supplierId,
        String purchaseMode,
        UUID deliveryStoreId,
        UUID deliveryWarehouseId,
        LocalDate expectedDeliveryDate,
        BigDecimal freightTotal,
        String terms,
        String notes,
        @NotEmpty @Valid List<Line> lines
) {
    public record Line(
            @NotNull UUID productId,
            @NotNull UUID uomId,
            @NotNull @Positive BigDecimal quantity,
            @NotNull BigDecimal unitRate,
            BigDecimal discountPercent,
            UUID taxCodeId,
            BigDecimal freightAlloc,
            LocalDate expectedDeliveryDate
    ) {}
}
