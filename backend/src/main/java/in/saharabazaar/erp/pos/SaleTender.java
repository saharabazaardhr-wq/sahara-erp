package in.saharabazaar.erp.pos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** POS tender line (split payment) — maps to pos.sale_tender (V008, §4.7). */
@Entity
@Table(schema = "pos", name = "sale_tender")
@Getter
@Setter
public class SaleTender {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    // CASH, UPI, CARD, GIFT_VOUCHER, STORE_CREDIT, LOYALTY_POINTS, OTHER
    @Column(name = "tender_type", nullable = false)
    private String tenderType;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "reference_no")
    private String referenceNo;

    @Column(name = "provider")
    private String provider;

    @Column(name = "idempotency_key")
    private String idempotencyKey;    // prevents duplicate payment capture (§4.7)

    @Column(name = "reconciled", nullable = false)
    private boolean reconciled = false;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
