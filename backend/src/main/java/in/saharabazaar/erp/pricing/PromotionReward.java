package in.saharabazaar.erp.pricing;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Promotion reward — maps to price.promotion_reward (V007). */
@Entity
@Table(schema = "price", name = "promotion_reward")
@Getter
@Setter
public class PromotionReward {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promotion_id", nullable = false)
    private Promotion promotion;

    @Column(name = "reward_type", nullable = false)
    private String rewardType;       // PERCENT_OFF, FIXED_OFF, FREE_QTY, BUNDLE_PRICE, POINTS

    @Column(name = "value")
    private BigDecimal value;

    @Column(name = "applies_to", nullable = false)
    private String appliesTo = "MATCHING";

    @Column(name = "target_product_id")
    private UUID targetProductId;

    @Column(name = "max_reward_qty")
    private BigDecimal maxRewardQty;
}
