package in.saharabazaar.erp.orders;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Order line — maps to ord.order_line (V015). line_net is DB-generated (read-only). */
@Entity
@Table(schema = "ord", name = "order_line")
@Getter
@Setter
public class OrderLine {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "uom_id", nullable = false)
    private UUID uomId;

    @Column(name = "qty", nullable = false)
    private BigDecimal qty;

    @Column(name = "unit_price", nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "discount_amount", nullable = false)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "line_net", insertable = false, updatable = false)
    private BigDecimal lineNet;

    @Column(name = "reserved_qty", nullable = false)
    private BigDecimal reservedQty = BigDecimal.ZERO;

    @Column(name = "picked_qty", nullable = false)
    private BigDecimal pickedQty = BigDecimal.ZERO;

    @Column(name = "substitute_product_id")
    private UUID substituteProductId;

    // ORDERED, RESERVED, PICKED, SUBSTITUTED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "ORDERED";
}
