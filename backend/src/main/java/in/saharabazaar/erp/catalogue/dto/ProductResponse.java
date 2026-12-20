package in.saharabazaar.erp.catalogue.dto;

import in.saharabazaar.erp.catalogue.Product;
import in.saharabazaar.erp.common.MasterStatus;

import java.math.BigDecimal;
import java.util.UUID;

/** API representation of a product (Blueprint §4.1). */
public record ProductResponse(
        UUID id,
        String sku,
        String name,
        String shortDesc,
        UUID brandId,
        UUID categoryId,
        String hsnSac,
        UUID taxCodeId,
        UUID baseUomId,
        BigDecimal mrp,
        BigDecimal sellingPrice,
        String costMethod,
        boolean foodFlag,
        boolean weighed,
        boolean batchTracked,
        boolean expiryTracked,
        MasterStatus status,
        Integer version
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(
                p.getId(), p.getSku(), p.getName(), p.getShortDesc(),
                p.getBrandId(), p.getCategoryId(), p.getHsnSac(), p.getTaxCodeId(),
                p.getBaseUomId(), p.getMrp(), p.getSellingPrice(), p.getCostMethod(),
                p.isFoodFlag(), p.isWeighed(), p.isBatchTracked(), p.isExpiryTracked(),
                p.getStatus(), p.getVersion());
    }
}
