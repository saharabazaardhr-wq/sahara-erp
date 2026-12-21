package in.saharabazaar.erp.finance;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Journal (voucher) header — maps to fin.journal (V011, §4.14). Double-entry. */
@Entity
@Table(schema = "fin", name = "journal")
@Getter
@Setter
public class Journal extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "document_no", nullable = false)
    private String documentNo;

    // JOURNAL, RECEIPT, PAYMENT, CONTRA, DEBIT_NOTE, CREDIT_NOTE, SALES, PURCHASE, ADJUSTMENT
    @Column(name = "voucher_type", nullable = false)
    private String voucherType;

    @Column(name = "document_date", nullable = false)
    private LocalDate documentDate = LocalDate.now();

    @Column(name = "posting_date", nullable = false)
    private LocalDate postingDate = LocalDate.now();

    @Column(name = "period_id")
    private UUID periodId;

    @Column(name = "narration")
    private String narration;

    @Column(name = "source_type")
    private String sourceType;

    @Column(name = "source_id")
    private UUID sourceId;

    // DRAFT, SUBMITTED, POSTED, REVERSED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "maker_id")
    private UUID makerId;

    @Column(name = "checker_id")
    private UUID checkerId;

    @Column(name = "posted_at")
    private Instant postedAt;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    /** Branch (core.store) this voucher belongs to. Null for company-level / F1 vouchers. */
    @Column(name = "branch_id")
    private UUID branchId;

    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<JournalLine> lines = new ArrayList<>();

    public void addLine(JournalLine l) { l.setJournal(this); lines.add(l); }
}
