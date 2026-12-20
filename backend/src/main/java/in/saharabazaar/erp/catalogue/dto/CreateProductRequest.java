package in.saharabazaar.erp.catalogue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

/** Payload to create a product (Blueprint §4.1). Validated before service call. */
public record CreateProductRequest(
        @NotBlank String sku,
        @NotBlank String name,
        String shortDesc,
        UUID brandId,
        UUID categoryId,
        String hsnSac,
        UUID taxCodeId,
        @NotNull UUID baseUomId,
        BigDecimal mrp,
        BigDecimal sellingPrice,
        String costMethod,
        boolean foodFlag,
        boolean weighed,
        boolean batchTracked,
        boolean expiryTracked
) {}
