package in.saharabazaar.erp.ops;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Store floor task — maps to ops.task (V010, §4.11). */
@Entity
@Table(schema = "ops", name = "task")
@Getter
@Setter
public class FloorTask extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    // REPLENISH, PRICE_VERIFY, FACING, CLEANING, EXPIRY_CHECK, PROMO_DISPLAY, OTHER
    @Column(name = "task_type", nullable = false)
    private String taskType;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "detail")
    private String detail;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "location_id")
    private UUID locationId;

    @Column(name = "priority", nullable = false)
    private String priority = "NORMAL";

    @Column(name = "requires_evidence", nullable = false)
    private boolean requiresEvidence = false;

    @Column(name = "requires_supervisor_verify", nullable = false)
    private boolean requiresSupervisorVerify = false;

    @Column(name = "assigned_to")
    private UUID assignedTo;

    @Column(name = "due_at")
    private Instant dueAt;

    // OPEN, ACCEPTED, IN_PROGRESS, COMPLETED, VERIFIED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "OPEN";

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "verified_by")
    private UUID verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "source_type")
    private String sourceType;

    @Column(name = "source_id")
    private UUID sourceId;
}
