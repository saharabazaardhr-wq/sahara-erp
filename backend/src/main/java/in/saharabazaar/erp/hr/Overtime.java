package in.saharabazaar.erp.hr;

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
import java.time.LocalDate;
import java.util.UUID;

/** Overtime record — maps to hr.overtime (V012, Blueprint §10). */
@Entity
@Table(schema = "hr", name = "overtime")
@Getter
@Setter
public class Overtime {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Column(name = "hours", nullable = false)
    private BigDecimal hours;

    @Column(name = "approved_by")
    private UUID approvedBy;

    // REQUESTED, APPROVED, REJECTED
    @Column(name = "status", nullable = false)
    private String status = "REQUESTED";

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}
