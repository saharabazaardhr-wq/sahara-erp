package in.saharabazaar.erp.returns;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Sale return / refund header — maps to pos.sale_return (V009, §4.9). */
@Entity
@Table(schema = "pos", name = "sale_return")
@Getter
@Setter
public class SaleReturn extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "document_no", nullable = false)
    private String documentNo;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate = LocalDate.now();

    @Column(name = "original_sale_id")
    private UUID originalSaleId;

    @Column(name = "is_exception", nullable = false)
    private boolean exception = false;

    @Column(name = "reason")
    private String reason;

    // CASH, UPI, CARD, STORE_CREDIT, ORIGINAL_TENDER
    @Column(name = "refund_tender")
    private String refundTender;

    @Column(name = "refund_amount", nullable = false)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    // DRAFT, APPROVED, REFUNDED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "approved_by")
    private UUID approvedBy;

    @OneToMany(mappedBy = "saleReturn", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SaleReturnLine> lines = new ArrayList<>();

    public void addLine(SaleReturnLine l) { l.setSaleReturn(this); lines.add(l); }
}
