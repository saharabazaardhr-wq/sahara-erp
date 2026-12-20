package in.saharabazaar.erp.pricing;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Promotion trigger condition — maps to price.promotion_condition (V007). */
@Entity
@Table(schema = "price", name = "promotion_condition")
@Getter
@Setter
public class PromotionCondition {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promotion_id", nullable = false)
    private Promotion promotion;

    @Column(name = "scope_type", nullable = false)
    private String scopeType;        // PRODUCT, CATEGORY, BRAND, BASKET

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(name = "brand_id")
    private UUID brandId;

    @Column(name = "min_qty")
    private BigDecimal minQty;

    @Column(name = "min_amount")
    private BigDecimal minAmount;
}
