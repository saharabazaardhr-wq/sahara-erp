package in.saharabazaar.erp.receiving;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Goods Receipt Note header — maps to proc.goods_receipt (V005, §4.5). */
@Entity
@Table(schema = "proc", name = "goods_receipt")
@Getter
@Setter
public class GoodsReceipt extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "document_no", nullable = false)
    private String documentNo;

    @Column(name = "document_date", nullable = false)
    private LocalDate documentDate = LocalDate.now();

    @Column(name = "po_id")
    private UUID poId;

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "receive_store_id")
    private UUID receiveStoreId;

    @Column(name = "receive_warehouse_id")
    private UUID receiveWarehouseId;

    @Column(name = "is_blind", nullable = false)
    private boolean blind = false;

    // DRAFT, INSPECTED, POSTED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "posted_at")
    private Instant postedAt;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "notes")
    private String notes;

    @OneToMany(mappedBy = "goodsReceipt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GoodsReceiptLine> lines = new ArrayList<>();

    public void addLine(GoodsReceiptLine line) {
        line.setGoodsReceipt(this);
        this.lines.add(line);
    }
}
