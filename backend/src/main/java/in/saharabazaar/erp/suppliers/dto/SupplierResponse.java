package in.saharabazaar.erp.suppliers.dto;

import in.saharabazaar.erp.common.MasterStatus;
import in.saharabazaar.erp.suppliers.Supplier;

import java.math.BigDecimal;
import java.util.UUID;

public record SupplierResponse(
        UUID id,
        String code,
        String legalName,
        String tradeName,
        String gstin,
        String pan,
        String paymentTerms,
        int creditDays,
        BigDecimal creditLimit,
        String onboardingStatus,
        MasterStatus status,
        Integer version
) {
    public static SupplierResponse from(Supplier s) {
        return new SupplierResponse(
                s.getId(), s.getCode(), s.getLegalName(), s.getTradeName(),
                s.getGstin(), s.getPan(), s.getPaymentTerms(), s.getCreditDays(),
                s.getCreditLimit(), s.getOnboardingStatus(), s.getStatus(), s.getVersion());
    }
}
