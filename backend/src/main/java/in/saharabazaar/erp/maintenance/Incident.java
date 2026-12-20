package in.saharabazaar.erp.maintenance;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

/** Incident register — maps to mnt.incident (V013, §4.16). Evidence is role-restricted. */
@Entity
@Table(schema = "mnt", name = "incident")
@Getter
@Setter
public class Incident {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "incident_no", nullable = false)
    private String incidentNo;

    // SAFETY, SECURITY, DAMAGE, SUSPECTED_THEFT, OTHER
    @Column(name = "incident_type", nullable = false)
    private String incidentType;

    @Column(name = "severity")
    private String severity;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @Column(name = "description")
    private String description;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Column(name = "evidence_url")
    private String evidenceUrl;

    // OPEN, INVESTIGATING, RESOLVED, CLOSED
    @Column(name = "status", nullable = false)
    private String status = "OPEN";

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "created_by")
    private UUID createdBy;
}
