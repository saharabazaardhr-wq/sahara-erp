package in.saharabazaar.erp.suppliers.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record CreateSupplierRequest(
        @NotBlank String code,
        @NotBlank String legalName,
        String tradeName,
        String gstin,
        String pan,
        String paymentTerms,
        Integer creditDays,
        BigDecimal creditLimit,
        String bankName,
        String bankAccount,
        String bankIfsc
) {}
