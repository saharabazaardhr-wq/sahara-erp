package in.saharabazaar.erp.procurement;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** PO line — maps to proc.purchase_order_line (V004). No audit columns on this table. */
@Entity
@Table(schema = "proc", name = "purchase_order_line")
@Getter
@Setter
public class PurchaseOrderLine {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "po_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "uom_id", nullable = false)
    private UUID uomId;

    @Column(name = "ordered_qty", nullable = false)
    private BigDecimal orderedQty;

    @Column(name = "received_qty", nullable = false)
    private BigDecimal receivedQty = BigDecimal.ZERO;

    @Column(name = "unit_rate", nullable = false)
    private BigDecimal unitRate;

    @Column(name = "discount_percent", nullable = false)
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @Column(name = "tax_code_id")
    private UUID taxCodeId;

    @Column(name = "freight_alloc", nullable = false)
    private BigDecimal freightAlloc = BigDecimal.ZERO;

    // DB GENERATED ALWAYS column: read-only to JPA (value computed by Postgres).
    @Column(name = "line_total", insertable = false, updatable = false)
    private BigDecimal lineTotal;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;
}
