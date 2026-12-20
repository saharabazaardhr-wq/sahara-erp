package in.saharabazaar.erp.pricing;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Promotion header — maps to price.promotion (V007, Blueprint §4.8). */
@Entity
@Table(schema = "price", name = "promotion")
@Getter
@Setter
public class Promotion extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "code", nullable = false)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    // PERCENT, FIXED, MULTIBUY, BUNDLE, QTY_BREAK, COUPON, LOYALTY_REDEEM
    @Column(name = "promo_type", nullable = false)
    private String promoType;

    @Column(name = "description")
    private String description;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at")
    private Instant endAt;

    @Column(name = "dow_mask")
    private String dowMask;          // 'Mon..Sun' bitmask like 1111100

    @Column(name = "time_from")
    private LocalTime timeFrom;

    @Column(name = "time_to")
    private LocalTime timeTo;

    @Column(name = "channel", nullable = false)
    private String channel = "STORE";

    @Column(name = "customer_segment")
    private String customerSegment;

    @Column(name = "stacking_priority", nullable = false)
    private int stackingPriority = 100;

    @Column(name = "is_exclusive", nullable = false)
    private boolean exclusive = false;

    @Column(name = "margin_floor_percent")
    private BigDecimal marginFloorPercent;

    @Column(name = "discount_cap_percent")
    private BigDecimal discountCapPercent;

    @Column(name = "budget_amount")
    private BigDecimal budgetAmount;

    @Column(name = "expected_margin_percent")
    private BigDecimal expectedMarginPercent;

    // DRAFT, SIMULATED, APPROVED, ACTIVE, PAUSED, EXPIRED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @OneToMany(mappedBy = "promotion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PromotionCondition> conditions = new ArrayList<>();

    @OneToMany(mappedBy = "promotion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PromotionReward> rewards = new ArrayList<>();

    public void addCondition(PromotionCondition c) { c.setPromotion(this); conditions.add(c); }
    public void addReward(PromotionReward r) { r.setPromotion(this); rewards.add(r); }
}
