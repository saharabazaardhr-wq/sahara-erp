package in.saharabazaar.erp.pricing.dto;

import in.saharabazaar.erp.pricing.Promotion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PromotionResponse(
        UUID id,
        String code,
        String name,
        String promoType,
        Instant startAt,
        Instant endAt,
        String channel,
        int stackingPriority,
        boolean exclusive,
        BigDecimal marginFloorPercent,
        BigDecimal discountCapPercent,
        String status,
        int conditionCount,
        int rewardCount,
        Integer version
) {
    public static PromotionResponse from(Promotion p) {
        return new PromotionResponse(
                p.getId(), p.getCode(), p.getName(), p.getPromoType(), p.getStartAt(), p.getEndAt(),
                p.getChannel(), p.getStackingPriority(), p.isExclusive(),
                p.getMarginFloorPercent(), p.getDiscountCapPercent(), p.getStatus(),
                p.getConditions().size(), p.getRewards().size(), p.getVersion());
    }
}
