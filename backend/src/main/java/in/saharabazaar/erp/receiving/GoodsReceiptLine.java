package in.saharabazaar.erp.receiving;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** GRN line — maps to proc.goods_receipt_line (V005). No audit columns. */
@Entity
@Table(schema = "proc", name = "goods_receipt_line")
@Getter
@Setter
public class GoodsReceiptLine {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grn_id", nullable = false)
    private GoodsReceipt goodsReceipt;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "po_line_id")
    private UUID poLineId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "uom_id", nullable = false)
    private UUID uomId;

    @Column(name = "received_qty", nullable = false)
    private BigDecimal receivedQty = BigDecimal.ZERO;

    @Column(name = "accepted_qty", nullable = false)
    private BigDecimal acceptedQty = BigDecimal.ZERO;

    @Column(name = "rejected_qty", nullable = false)
    private BigDecimal rejectedQty = BigDecimal.ZERO;

    @Column(name = "short_qty", nullable = false)
    private BigDecimal shortQty = BigDecimal.ZERO;

    @Column(name = "excess_qty", nullable = false)
    private BigDecimal excessQty = BigDecimal.ZERO;

    @Column(name = "batch_no")
    private String batchNo;

    @Column(name = "mfg_date")
    private LocalDate mfgDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "received_temp")
    private BigDecimal receivedTemp;

    @Column(name = "unit_rate")
    private BigDecimal unitRate;

    @Column(name = "po_unit_rate")
    private BigDecimal poUnitRate;

    @Column(name = "reject_reason")
    private String rejectReason;
}
