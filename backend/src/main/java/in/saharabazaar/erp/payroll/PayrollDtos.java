package in.saharabazaar.erp.payroll;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Phase 3 DTOs — Payroll, statutory, advances, reimbursements (Blueprint §8–12). */
public final class PayrollDtos {
    private PayrollDtos() {}

    private static BigDecimal nz(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }

    // ---- Salary structure ----
    public record UpsertSalaryStructureRequest(
            @NotNull UUID employeeId, BigDecimal basic, BigDecimal hra, BigDecimal da,
            BigDecimal conveyance, BigDecimal specialAllowance, BigDecimal otherAllowance, LocalDate effectiveFrom) {}

    public record SalaryStructureRow(UUID id, UUID employeeId, BigDecimal basic, BigDecimal hra, BigDecimal da,
                                     BigDecimal conveyance, BigDecimal specialAllowance, BigDecimal otherAllowance,
                                     BigDecimal gross) {
        public static SalaryStructureRow from(SalaryStructure s) {
            BigDecimal gross = s.getBasic().add(s.getHra()).add(s.getDa()).add(s.getConveyance())
                    .add(s.getSpecialAllowance()).add(s.getOtherAllowance());
            return new SalaryStructureRow(s.getId(), s.getEmployeeId(), s.getBasic(), s.getHra(), s.getDa(),
                    s.getConveyance(), s.getSpecialAllowance(), s.getOtherAllowance(), gross);
        }
    }

    // ---- Statutory config ----
    public record StatutoryConfigRow(LocalDate effectiveFrom, BigDecimal pfEmployeePct, BigDecimal pfWageCeiling,
                                     BigDecimal esiEmployeePct, BigDecimal esiWageCeiling, BigDecimal professionalTax) {
        public static StatutoryConfigRow from(StatutoryConfig c) {
            return new StatutoryConfigRow(c.getEffectiveFrom(), c.getPfEmployeePct(), c.getPfWageCeiling(),
                    c.getEsiEmployeePct(), c.getEsiWageCeiling(), c.getProfessionalTax());
        }
    }

    // ---- Payroll run ----
    public record CreateRunRequest(@NotBlank String periodCode) {}

    public record RunRow(UUID id, String periodCode, String status, Integer version) {
        public static RunRow from(PayrollRun r) {
            return new RunRow(r.getId(), r.getPeriodCode(), r.getStatus(), r.getVersion());
        }
    }

    public record PayrollLineRow(UUID id, UUID employeeId, BigDecimal basic, BigDecimal allowances,
                                 BigDecimal grossEarnings, BigDecimal pf, BigDecimal esi, BigDecimal professionalTax,
                                 BigDecimal advanceRecovery, BigDecimal deductions, BigDecimal netPay,
                                 BigDecimal presentDays, BigDecimal paidDays, BigDecimal monthDays) {
        public static PayrollLineRow from(PayrollLine l) {
            return new PayrollLineRow(l.getId(), l.getEmployeeId(), l.getBasic(), l.getAllowances(),
                    l.getGrossEarnings(), l.getPf(), l.getEsi(), l.getProfessionalTax(),
                    l.getAdvanceRecovery(), l.getDeductions(), l.getNetPay(),
                    l.getPresentDays(), l.getPaidDays(), l.getMonthDays());
        }
    }

    // ---- Advances ----
    public record CreateAdvanceRequest(
            @NotNull UUID employeeId, String advanceType, @NotNull BigDecimal amount, Integer installments, String reason) {}

    public record RecoverRequest(@NotNull BigDecimal amount) {}

    public record AdvanceRow(UUID id, UUID employeeId, String advanceType, BigDecimal amount, Integer installments,
                             BigDecimal recoveredAmount, String status) {
        public static AdvanceRow from(StaffAdvance a) {
            return new AdvanceRow(a.getId(), a.getEmployeeId(), a.getAdvanceType(), a.getAmount(),
                    a.getInstallments(), a.getRecoveredAmount(), a.getStatus());
        }
    }

    // ---- Reimbursements ----
    public record CreateReimbursementRequest(
            @NotNull UUID employeeId, @NotBlank String expenseType, @NotNull BigDecimal amount, String description) {}

    public record ReimbursementRow(UUID id, UUID employeeId, String expenseType, BigDecimal amount,
                                   String description, String status) {
        public static ReimbursementRow from(Reimbursement r) {
            return new ReimbursementRow(r.getId(), r.getEmployeeId(), r.getExpenseType(), r.getAmount(),
                    r.getDescription(), r.getStatus());
        }
    }
}
