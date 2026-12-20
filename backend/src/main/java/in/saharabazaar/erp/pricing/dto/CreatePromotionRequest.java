package in.saharabazaar.erp.pricing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Create-promotion payload (Blueprint §4.8). */
public record CreatePromotionRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotBlank String promoType,
        String description,
        @NotNull Instant startAt,
        Instant endAt,
        String dowMask,
        LocalTime timeFrom,
        LocalTime timeTo,
        String channel,
        String customerSegment,
        Integer stackingPriority,
        boolean exclusive,
        BigDecimal marginFloorPercent,
        BigDecimal discountCapPercent,
        BigDecimal budgetAmount,
        @Valid List<Condition> conditions,
        @Valid List<Reward> rewards
) {
    public record Condition(
            @NotBlank String scopeType, UUID productId, UUID categoryId, UUID brandId,
            BigDecimal minQty, BigDecimal minAmount) {}

    public record Reward(
            @NotBlank String rewardType, BigDecimal value, String appliesTo,
            UUID targetProductId, BigDecimal maxRewardQty) {}
}
