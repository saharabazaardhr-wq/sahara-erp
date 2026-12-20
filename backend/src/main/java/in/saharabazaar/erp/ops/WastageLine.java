package in.saharabazaar.erp.ops;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Wastage line — maps to ops.wastage_line (V010). */
@Entity
@Table(schema = "ops", name = "wastage_line")
@Getter
@Setter
public class WastageLine {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wastage_id", nullable = false)
    private Wastage wastage;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "location_id")
    private UUID locationId;

    @Column(name = "batch_no")
    private String batchNo;

    @Column(name = "qty", nullable = false)
    private BigDecimal qty;

    @Column(name = "unit")
    private String unit;

    @Column(name = "unit_cost")
    private BigDecimal unitCost;

    @Column(name = "total_cost")
    private BigDecimal totalCost;

    // EXPIRY, DAMAGE, HANDLING, QUALITY_REJECT, THEFT_SUSPECTED, COUNT_VARIANCE, OTHER
    @Column(name = "reason_code", nullable = false)
    private String reasonCode;

    @Column(name = "evidence_url")
    private String evidenceUrl;
}
