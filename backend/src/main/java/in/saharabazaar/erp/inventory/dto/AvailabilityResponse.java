package in.saharabazaar.erp.inventory.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Available-to-promise snapshot for a product (optionally within a store), §4.6. */
public record AvailabilityResponse(
        UUID productId,
        UUID storeId,
        BigDecimal onHand,
        BigDecimal reserved,
        BigDecimal availableToSell
) {}
