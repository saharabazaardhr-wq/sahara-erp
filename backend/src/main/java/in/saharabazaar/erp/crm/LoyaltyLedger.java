package in.saharabazaar.erp.crm;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Loyalty points ledger — maps to crm.loyalty_ledger (V009).
 * Append-only; a DB trigger keeps loyalty_account.points_balance in step.
 */
@Entity
@Table(schema = "crm", name = "loyalty_ledger")
@Getter
@Setter
public class LoyaltyLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    // EARN, REDEEM, EXPIRY, REVERSAL, ADJUSTMENT
    @Column(name = "entry_type", nullable = false)
    private String entryType;

    @Column(name = "points", nullable = false)
    private BigDecimal points;        // signed

    @Column(name = "source_type")
    private String sourceType;

    @Column(name = "source_id")
    private UUID sourceId;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Column(name = "reason")
    private String reason;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "created_by")
    private UUID createdBy;
}
