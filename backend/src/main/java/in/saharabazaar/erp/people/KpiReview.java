package in.saharabazaar.erp.people;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Performance / KPI review — hr.kpi_review (V021, Blueprint §12/#13). */
@Entity
@Table(schema = "hr", name = "kpi_review")
@Getter
@Setter
public class KpiReview {
    @Id @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "employee_id", nullable = false) private UUID employeeId;
    @Column(name = "period_code", nullable = false) private String periodCode;
    @Column(name = "kpi_area") private String kpiArea;
    @Column(name = "score") private BigDecimal score;
    @Column(name = "rating") private String rating;
    @Column(name = "remarks") private String remarks;
    @Column(name = "reviewer_id") private UUID reviewerId;
    @Column(name = "status", nullable = false) private String status = "DRAFT";
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
