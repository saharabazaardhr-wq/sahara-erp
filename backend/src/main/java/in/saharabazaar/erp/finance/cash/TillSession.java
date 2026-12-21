package in.saharabazaar.erp.finance.cash;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** POS till session / shift (fin.till_session): float -> expected -> counted -> short/excess -> approval. */
@Entity @Table(schema = "fin", name = "till_session") @Getter @Setter
public class TillSession extends BaseEntity {
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "branch_id", nullable = false) private UUID branchId;
    @Column(name = "cash_book_id", nullable = false) private UUID cashBookId;
    @Column(name = "terminal_code") private String terminalCode;
    @Column(name = "cashier_id") private UUID cashierId;
    @Column(name = "opened_at", nullable = false) private Instant openedAt = Instant.now();
    @Column(name = "opening_float", nullable = false) private BigDecimal openingFloat = BigDecimal.ZERO;
    @Column(name = "expected_cash") private BigDecimal expectedCash;
    @Column(name = "counted_cash") private BigDecimal countedCash;
    @Column(name = "short_excess") private BigDecimal shortExcess; // counted - expected (negative = short)
    @Column(name = "status", nullable = false) private String status = "OPEN"; // OPEN, COUNTED, APPROVED, REJECTED
    @Column(name = "supervisor_id") private UUID supervisorId;
    @Column(name = "approved_at") private Instant approvedAt;
    @Column(name = "notes") private String notes;
}
