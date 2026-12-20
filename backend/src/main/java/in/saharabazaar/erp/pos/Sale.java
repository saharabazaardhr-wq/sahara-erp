package in.saharabazaar.erp.pos;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** POS sale (bill) header — maps to pos.sale (V008, §4.7, §11.1). */
@Entity
@Table(schema = "pos", name = "sale")
@Getter
@Setter
public class Sale extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "terminal_id", nullable = false)
    private UUID terminalId;

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "cashier_id", nullable = false)
    private UUID cashierId;

    @Column(name = "customer_id")
    private UUID customerId;         // null = anonymous (§4.10)

    @Column(name = "invoice_no")
    private String invoiceNo;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate = LocalDate.now();

    @Column(name = "transaction_uuid", nullable = false, updatable = false)
    private UUID transactionUuid;    // globally unique; duplicate replay returns prior result

    @Column(name = "terminal_seq", nullable = false)
    private long terminalSeq;

    @Column(name = "catalog_version")
    private String catalogVersion;

    @Column(name = "is_offline_origin", nullable = false)
    private boolean offlineOrigin = false;

    @Column(name = "gross_amount", nullable = false)
    private BigDecimal grossAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "net_amount", nullable = false)
    private BigDecimal netAmount = BigDecimal.ZERO;

    @Column(name = "rounding_amount", nullable = false)
    private BigDecimal roundingAmount = BigDecimal.ZERO;

    @Column(name = "payable_amount", nullable = false)
    private BigDecimal payableAmount = BigDecimal.ZERO;

    // DRAFT, SUSPENDED, COMPLETED, VOIDED, RETURNED, PARTIALLY_RETURNED
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "inventory_posted", nullable = false)
    private boolean inventoryPosted = false;

    @Column(name = "finance_posted", nullable = false)
    private boolean financePosted = false;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SaleLine> lines = new ArrayList<>();

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SaleTender> tenders = new ArrayList<>();

    public void addLine(SaleLine l) { l.setSale(this); lines.add(l); }
    public void addTender(SaleTender t) { t.setSale(this); tenders.add(t); }
}
