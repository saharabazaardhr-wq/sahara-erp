package in.saharabazaar.erp.payroll;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Advance / loan — hr.staff_advance (V020, Blueprint §11). */
@Entity
@Table(schema = "hr", name = "staff_advance")
@Getter
@Setter
public class StaffAdvance {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    // ADVANCE, LOAN, FESTIVAL
    @Column(name = "advance_type", nullable = false)
    private String advanceType = "ADVANCE";

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "installments", nullable = false)
    private Integer installments = 1;

    @Column(name = "recovered_amount", nullable = false)
    private BigDecimal recoveredAmount = BigDecimal.ZERO;

    @Column(name = "reason")
    private String reason;

    // REQUESTED, APPROVED, REJECTED, CLOSED
    @Column(name = "status", nullable = false)
    private String status = "REQUESTED";

    @Column(name = "approved_by")
    private UUID approvedBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}
