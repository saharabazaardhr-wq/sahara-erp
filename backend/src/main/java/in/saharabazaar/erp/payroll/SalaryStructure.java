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
import java.time.LocalDate;
import java.util.UUID;

/** Salary structure — hr.salary_structure (V020, Blueprint §8). */
@Entity
@Table(schema = "hr", name = "salary_structure")
@Getter
@Setter
public class SalaryStructure {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "basic", nullable = false)
    private BigDecimal basic = BigDecimal.ZERO;

    @Column(name = "hra", nullable = false)
    private BigDecimal hra = BigDecimal.ZERO;

    @Column(name = "da", nullable = false)
    private BigDecimal da = BigDecimal.ZERO;

    @Column(name = "conveyance", nullable = false)
    private BigDecimal conveyance = BigDecimal.ZERO;

    @Column(name = "special_allowance", nullable = false)
    private BigDecimal specialAllowance = BigDecimal.ZERO;

    @Column(name = "other_allowance", nullable = false)
    private BigDecimal otherAllowance = BigDecimal.ZERO;

    @Column(name = "effective_from")
    private LocalDate effectiveFrom;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}
