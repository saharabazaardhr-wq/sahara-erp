package in.saharabazaar.erp.analytics;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Anomaly signal — maps to rpt.anomaly_event (V014, §4.18). Advisory only. */
@Entity
@Table(schema = "rpt", name = "anomaly_event")
@Getter
@Setter
public class AnomalyEvent {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id")
    private UUID storeId;

    // UNUSUAL_REFUND, REPEATED_VOID, MARGIN_BELOW_FLOOR, UNUSUAL_ADJUSTMENT, CASH_VARIANCE, OTHER
    @Column(name = "signal_type", nullable = false)
    private String signalType;

    @Column(name = "severity", nullable = false)
    private String severity = "MEDIUM";

    @Column(name = "subject_type")
    private String subjectType;

    @Column(name = "subject_id")
    private UUID subjectId;

    @Column(name = "detail", nullable = false)
    private String detail;

    @Column(name = "metric_value")
    private BigDecimal metricValue;

    @Column(name = "threshold")
    private BigDecimal threshold;

    @Column(name = "data_as_of", nullable = false)
    private Instant dataAsOf;

    // OPEN, REVIEWED, DISMISSED, ESCALATED
    @Column(name = "status", nullable = false)
    private String status = "OPEN";

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}
