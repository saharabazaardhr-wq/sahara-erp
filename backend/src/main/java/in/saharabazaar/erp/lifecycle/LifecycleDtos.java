package in.saharabazaar.erp.lifecycle;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Phase 6 DTOs — Contractor, Promotion/Transfer, Exit & F&F, Assets, Welfare. */
public final class LifecycleDtos {
    private LifecycleDtos() {}

    // Contractor
    public record CreateContractorRequest(@NotBlank String agencyName, String serviceType, String contact,
                                          String licenseNo, Boolean pfCompliant, Boolean esiCompliant, LocalDate contractEnd) {}
    public record ContractorRow(UUID id, String agencyName, String serviceType, String contact, String licenseNo,
                                boolean pfCompliant, boolean esiCompliant, LocalDate contractEnd, String status) {
        public static ContractorRow from(Contractor c) {
            return new ContractorRow(c.getId(), c.getAgencyName(), c.getServiceType(), c.getContact(), c.getLicenseNo(),
                    c.isPfCompliant(), c.isEsiCompliant(), c.getContractEnd(), c.getStatus());
        }
    }

    // Promotion / transfer
    public record CreatePtRequest(@NotNull UUID employeeId, @NotBlank String changeType, String fromValue,
                                  String toValue, LocalDate effectiveDate) {}
    public record PtRow(UUID id, UUID employeeId, String changeType, String fromValue, String toValue,
                        LocalDate effectiveDate, String status) {
        public static PtRow from(PromotionTransfer p) {
            return new PtRow(p.getId(), p.getEmployeeId(), p.getChangeType(), p.getFromValue(), p.getToValue(),
                    p.getEffectiveDate(), p.getStatus());
        }
    }

    // Exit & F&F
    public record CreateExitRequest(@NotNull UUID employeeId, LocalDate resignationDate, LocalDate lastWorkingDay,
                                    String reason, Integer noticeDays) {}
    public record SettleRequest(BigDecimal leaveEncashment, BigDecimal gratuity, BigDecimal otherDues, BigDecimal deductions) {}
    public record ExitRow(UUID id, UUID employeeId, LocalDate resignationDate, LocalDate lastWorkingDay, String reason,
                          Integer noticeDays, BigDecimal leaveEncashment, BigDecimal gratuity, BigDecimal otherDues,
                          BigDecimal deductions, BigDecimal netSettlement, String status) {
        public static ExitRow from(ExitRecord e) {
            return new ExitRow(e.getId(), e.getEmployeeId(), e.getResignationDate(), e.getLastWorkingDay(), e.getReason(),
                    e.getNoticeDays(), e.getLeaveEncashment(), e.getGratuity(), e.getOtherDues(), e.getDeductions(),
                    e.getNetSettlement(), e.getStatus());
        }
    }

    // Asset
    public record CreateAssetRequest(@NotBlank String assetType, String code, UUID assignedTo, LocalDate issueDate) {}
    public record AssetRow(UUID id, String assetType, String code, UUID assignedTo, LocalDate issueDate,
                           LocalDate returnDate, String status) {
        public static AssetRow from(Asset a) {
            return new AssetRow(a.getId(), a.getAssetType(), a.getCode(), a.getAssignedTo(), a.getIssueDate(),
                    a.getReturnDate(), a.getStatus());
        }
    }

    // Welfare
    public record CreateWelfareRequest(UUID employeeId, @NotBlank String benefitType, String description, LocalDate benefitDate) {}
    public record WelfareRow(UUID id, UUID employeeId, String benefitType, String description, LocalDate benefitDate) {
        public static WelfareRow from(Welfare w) {
            return new WelfareRow(w.getId(), w.getEmployeeId(), w.getBenefitType(), w.getDescription(), w.getBenefitDate());
        }
    }
}
