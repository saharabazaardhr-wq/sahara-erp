package in.saharabazaar.erp.finance.cash;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Cash movement (fin.cash_txn). Every POSTED movement links to one idempotent GL journal. */
@Entity @Table(schema = "fin", name = "cash_txn") @Getter @Setter
public class CashTxn extends BaseEntity {
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "cash_book_id", nullable = false) private UUID cashBookId;
    @Column(name = "branch_id", nullable = false) private UUID branchId;
    @Column(name = "txn_date", nullable = false) private LocalDate txnDate = LocalDate.now();
    // OPENING_FLOAT, SALE, PAYOUT, DEPOSIT_TO_BANK, TRANSFER_OUT, TRANSFER_IN, PETTY_EXPENSE, PETTY_TOPUP, SHORT_EXCESS, ADJUSTMENT
    @Column(name = "txn_type", nullable = false) private String txnType;
    @Column(name = "direction", nullable = false) private String direction; // IN, OUT
    @Column(name = "amount", nullable = false) private BigDecimal amount = BigDecimal.ZERO;
    @Column(name = "counter_cash_book_id") private UUID counterCashBookId;  // transfers
    @Column(name = "bank_account_id") private UUID bankAccountId;           // deposit-to-bank
    @Column(name = "contra_account_id") private UUID contraAccountId;       // expense/income side
    @Column(name = "till_session_id") private UUID tillSessionId;
    @Column(name = "reference_no") private String referenceNo;
    @Column(name = "bill_photo_url") private String billPhotoUrl;
    @Column(name = "narration") private String narration;
    @Column(name = "journal_id") private UUID journalId;
    @Column(name = "status", nullable = false) private String status = "POSTED"; // POSTED, CANCELLED
}
