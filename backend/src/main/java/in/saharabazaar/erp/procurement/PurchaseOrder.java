package in.saharabazaar.erp.procurement;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Purchase order header — maps to proc.purchase_order (V004, Blueprint §4.4). */
@Entity
@Table(schema = "proc", name = "purchase_order")
@Getter
@Setter
public class PurchaseOrder extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "document_no", nullable = false)
    private String documentNo;

    @Column(name = "document_date", nullable = false)
    private LocalDate documentDate = LocalDate.now();

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "purchase_mode", nullable = false)
    private String purchaseMode = "CENTRAL";

    @Column(name = "delivery_store_id")
    private UUID deliveryStoreId;

    @Column(name = "delivery_warehouse_id")
    private UUID deliveryWarehouseId;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(name = "currency", nullable = false)
    private String currency = "INR";

    @Column(name = "freight_total", nullable = false)
    private BigDecimal freightTotal = BigDecimal.ZERO;

    @Column(name = "terms")
    private String terms;

    // Lifecycle: DRAFT, SUBMITTED, APPROVED, SENT, PARTIALLY_RECEIVED, RECEIVED, INVOICED, CLOSED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "amendment_no", nullable = false)
    private int amendmentNo = 0;

    @Column(name = "requisition_id")
    private UUID requisitionId;

    @Column(name = "quotation_id")
    private UUID quotationId;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "notes")
    private String notes;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    public void addLine(PurchaseOrderLine line) {
        line.setPurchaseOrder(this);
        this.lines.add(line);
    }
}
