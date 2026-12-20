package in.saharabazaar.erp.payroll;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Payroll line (per employee) — hr.payroll_line (V012 + V020 breakdown). */
@Entity
@Table(schema = "hr", name = "payroll_line")
@Getter
@Setter
public class PayrollLine {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "payroll_run_id", nullable = false)
    private UUID payrollRunId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "gross_earnings", nullable = false)
    private BigDecimal grossEarnings = BigDecimal.ZERO;

    @Column(name = "deductions", nullable = false)
    private BigDecimal deductions = BigDecimal.ZERO;

    @Column(name = "net_pay", nullable = false)
    private BigDecimal netPay = BigDecimal.ZERO;

    @Column(name = "basic", nullable = false)
    private BigDecimal basic = BigDecimal.ZERO;

    @Column(name = "allowances", nullable = false)
    private BigDecimal allowances = BigDecimal.ZERO;

    @Column(name = "pf", nullable = false)
    private BigDecimal pf = BigDecimal.ZERO;

    @Column(name = "esi", nullable = false)
    private BigDecimal esi = BigDecimal.ZERO;

    @Column(name = "professional_tax", nullable = false)
    private BigDecimal professionalTax = BigDecimal.ZERO;

    @Column(name = "advance_recovery", nullable = false)
    private BigDecimal advanceRecovery = BigDecimal.ZERO;

    @Column(name = "present_days", nullable = false)
    private BigDecimal presentDays = BigDecimal.ZERO;

    @Column(name = "paid_days", nullable = false)
    private BigDecimal paidDays = BigDecimal.ZERO;

    @Column(name = "month_days", nullable = false)
    private BigDecimal monthDays = BigDecimal.ZERO;
}
