package in.saharabazaar.erp.inventory;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Immutable stock movement ledger — maps to inv.stock_movement (V006, §8.4).
 * INSERT-ONLY: the DB blocks UPDATE/DELETE and a trigger maintains the
 * inv.stock_balance projection. This entity is therefore only ever persisted,
 * never modified.
 */
@Entity
@Table(schema = "inv", name = "stock_movement")
@Getter
@Setter
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Long id;

    @Column(name = "movement_uuid", nullable = false, updatable = false)
    private UUID movementUuid = UUID.randomUUID();

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "warehouse_id")
    private UUID warehouseId;

    @Column(name = "location_id")
    private UUID locationId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "batch_no")
    private String batchNo;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "stock_status", nullable = false, columnDefinition = "inv.stock_status")
    private StockStatus stockStatus = StockStatus.SELLABLE;

    @Column(name = "qty", nullable = false)
    private BigDecimal qty;              // signed: + into, - out of (status,location)

    @Column(name = "uom_id", nullable = false)
    private UUID uomId;

    @Column(name = "unit_cost")
    private BigDecimal unitCost;

    @Column(name = "movement_type", nullable = false)
    private String movementType;         // RECEIPT, SALE, TRANSFER_IN/OUT, ADJUSTMENT...

    @Column(name = "source_type", nullable = false)
    private String sourceType;           // GRN, POS_SALE, TRANSFER, COUNT...

    @Column(name = "source_id")
    private UUID sourceId;

    @Column(name = "source_line_id")
    private UUID sourceLineId;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate = LocalDate.now();

    @Column(name = "posted_by")
    private UUID postedBy;

    @Column(name = "reason_code")
    private String reasonCode;

    @Column(name = "correlation_id")
    private UUID correlationId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
