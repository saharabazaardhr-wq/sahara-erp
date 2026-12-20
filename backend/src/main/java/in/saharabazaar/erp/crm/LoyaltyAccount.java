package in.saharabazaar.erp.crm;

import in.saharabazaar.erp.common.MasterStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Loyalty account — maps to crm.loyalty_account (V009, §4.10).
 * points_balance is a projection maintained by a DB trigger from the ledger,
 * so it is read-only to the ORM (updatable=false).
 */
@Entity
@Table(schema = "crm", name = "loyalty_account")
@Getter
@Setter
public class LoyaltyAccount {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "points_balance", nullable = false, updatable = false)
    private BigDecimal pointsBalance = BigDecimal.ZERO;

    @Column(name = "tier")
    private String tier;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "core.master_status")
    private MasterStatus status = MasterStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Integer version;
}
