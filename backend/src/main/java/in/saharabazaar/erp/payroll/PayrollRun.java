package in.saharabazaar.erp.payroll;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Payroll run — hr.payroll_run (V012, Blueprint §8). */
@Entity
@Table(schema = "hr", name = "payroll_run")
@Getter
@Setter
public class PayrollRun extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "period_code", nullable = false)
    private String periodCode;

    // DRAFT, CALCULATED, APPROVED, POSTED, PAID
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "journal_id")
    private UUID journalId;
}
