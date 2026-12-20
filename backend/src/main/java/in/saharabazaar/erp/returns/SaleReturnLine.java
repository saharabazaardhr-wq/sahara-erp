package in.saharabazaar.erp.returns;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Sale return line — maps to pos.sale_return_line (V009). */
@Entity
@Table(schema = "pos", name = "sale_return_line")
@Getter
@Setter
public class SaleReturnLine {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "return_id", nullable = false)
    private SaleReturn saleReturn;

    @Column(name = "original_line_id")
    private UUID originalLineId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "uom_id", nullable = false)
    private UUID uomId;

    @Column(name = "qty", nullable = false)
    private BigDecimal qty;

    @Column(name = "condition")
    private String condition;

    // INSPECT, SELLABLE, QUARANTINE, SUPPLIER_RETURN, WRITE_OFF
    @Column(name = "disposition", nullable = false)
    private String disposition = "INSPECT";

    @Column(name = "refund_amount", nullable = false)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false)
    private BigDecimal taxAmount = BigDecimal.ZERO;
}
