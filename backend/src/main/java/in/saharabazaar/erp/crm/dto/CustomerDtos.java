package in.saharabazaar.erp.crm.dto;

import in.saharabazaar.erp.common.MasterStatus;
import in.saharabazaar.erp.crm.Customer;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.util.UUID;

/** Customer + loyalty DTOs (Blueprint §4.10). */
public final class CustomerDtos {
    private CustomerDtos() {}

    public record CreateCustomerRequest(
            @NotBlank String mobile,
            String email,
            String name,
            String segmentCode,
            boolean consentGiven,
            String consentSource
    ) {}

    public record CustomerResponse(
            UUID id, String mobile, String email, String name,
            String segmentCode, boolean anonymized, MasterStatus status, Integer version) {
        public static CustomerResponse from(Customer c) {
            return new CustomerResponse(c.getId(), c.getMobile(), c.getEmail(), c.getName(),
                    c.getSegmentCode(), c.isAnonymized(), c.getStatus(), c.getVersion());
        }
    }

    public record LoyaltyBalanceResponse(UUID customerId, UUID accountId, BigDecimal pointsBalance, String tier) {}

    public record LoyaltyPostRequest(
            @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Positive BigDecimal points,
            String sourceType,
            UUID sourceId,
            String reason
    ) {}
}
