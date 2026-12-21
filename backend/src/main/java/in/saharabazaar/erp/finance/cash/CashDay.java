package in.saharabazaar.erp.finance.cash;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Daily cash book (fin.cash_day) — opening carried from prior day's closing; LOCKED freezes the day. */
@Entity @Table(schema = "fin", name = "cash_day") @Getter @Setter
public class CashDay {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "cash_book_id", nullable = false) private UUID cashBookId;
    @Column(name = "book_date", nullable = false) private LocalDate bookDate;
    @Column(name = "opening_balance", nullable = false) private BigDecimal openingBalance = BigDecimal.ZERO;
    @Column(name = "closing_balance") private BigDecimal closingBalance;
    @Column(name = "status", nullable = false) private String status = "OPEN"; // OPEN, LOCKED
    @Column(name = "locked_by") private UUID lockedBy;
    @Column(name = "locked_at") private Instant lockedAt;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
    @Version @Column(name = "version") private Integer version;
}
