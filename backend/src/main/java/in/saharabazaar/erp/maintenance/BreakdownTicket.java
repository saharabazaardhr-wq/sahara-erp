package in.saharabazaar.erp.maintenance;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Breakdown / maintenance ticket — maps to mnt.breakdown_ticket (V013). */
@Entity
@Table(schema = "mnt", name = "breakdown_ticket")
@Getter
@Setter
public class BreakdownTicket {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "equipment_id", nullable = false)
    private UUID equipmentId;

    @Column(name = "ticket_no", nullable = false)
    private String ticketNo;

    @CreationTimestamp
    @Column(name = "reported_at", updatable = false)
    private Instant reportedAt;

    @Column(name = "reported_by")
    private UUID reportedBy;

    @Column(name = "issue", nullable = false)
    private String issue;

    @Column(name = "severity")
    private String severity;

    @Column(name = "vendor")
    private String vendor;

    @Column(name = "cost")
    private BigDecimal cost;

    @Column(name = "downtime_minutes")
    private Integer downtimeMinutes;

    // OPEN, IN_PROGRESS, RESOLVED, CLOSED
    @Column(name = "status", nullable = false)
    private String status = "OPEN";

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "closure_evidence_url")
    private String closureEvidenceUrl;
}
