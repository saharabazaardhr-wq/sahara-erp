package in.saharabazaar.erp.pos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** POS sale line — maps to pos.sale_line (V008). */
@Entity
@Table(schema = "pos", name = "sale_line")
@Getter
@Setter
public class SaleLine {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "barcode_scanned")
    private String barcodeScanned;

    @Column(name = "uom_id", nullable = false)
    private UUID uomId;

    @Column(name = "qty", nullable = false)
    private BigDecimal qty;

    @Column(name = "weight")
    private BigDecimal weight;

    @Column(name = "unit_price", nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "mrp")
    private BigDecimal mrp;

    @Column(name = "unit_cost")
    private BigDecimal unitCost;

    @Column(name = "discount_amount", nullable = false)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "tax_code_id")
    private UUID taxCodeId;

    @Column(name = "tax_amount", nullable = false)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "line_net", nullable = false)
    private BigDecimal lineNet = BigDecimal.ZERO;

    @Column(name = "is_below_margin_floor", nullable = false)
    private boolean belowMarginFloor = false;
}
