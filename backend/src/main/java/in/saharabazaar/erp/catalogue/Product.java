package in.saharabazaar.erp.catalogue;

import in.saharabazaar.erp.common.BaseEntity;
import in.saharabazaar.erp.common.MasterStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Product / SKU master — maps to cat.product (migration V002, Blueprint §4.1).
 * Foreign keys are kept as UUID columns in this scaffold slice; richer
 * associations can be added per module as the API surface grows.
 */
@Entity
@Table(schema = "cat", name = "product")
@Getter
@Setter
public class Product extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "sku", nullable = false)
    private String sku;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "short_desc")
    private String shortDesc;

    @Column(name = "brand_id")
    private UUID brandId;

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(name = "hsn_sac")
    private String hsnSac;

    @Column(name = "tax_code_id")
    private UUID taxCodeId;

    @Column(name = "base_uom_id", nullable = false)
    private UUID baseUomId;

    @Column(name = "purchase_uom_id")
    private UUID purchaseUomId;

    @Column(name = "sale_uom_id")
    private UUID saleUomId;

    @Column(name = "mrp")
    private BigDecimal mrp;

    @Column(name = "selling_price")
    private BigDecimal sellingPrice;

    @Column(name = "cost_method", nullable = false)
    private String costMethod = "WEIGHTED_AVG";

    @Column(name = "food_flag", nullable = false)
    private boolean foodFlag = false;

    @Column(name = "is_weighed", nullable = false)
    private boolean weighed = false;

    @Column(name = "storage_req")
    private String storageReq;

    @Column(name = "is_batch_tracked", nullable = false)
    private boolean batchTracked = false;

    @Column(name = "is_expiry_tracked", nullable = false)
    private boolean expiryTracked = false;

    @Column(name = "replacement_sku_id")
    private UUID replacementSkuId;

    // PostgreSQL named enum core.master_status (labels must match MasterStatus)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "core.master_status")
    private MasterStatus status = MasterStatus.ACTIVE;
}
