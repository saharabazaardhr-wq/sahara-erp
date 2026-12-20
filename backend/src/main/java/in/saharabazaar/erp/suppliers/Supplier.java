package in.saharabazaar.erp.suppliers;

import in.saharabazaar.erp.common.BaseEntity;
import in.saharabazaar.erp.common.MasterStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

/** Supplier master — maps to proc.supplier (migration V003, Blueprint §4.3). */
@Entity
@Table(schema = "proc", name = "supplier")
@Getter
@Setter
public class Supplier extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "code", nullable = false)
    private String code;

    @Column(name = "legal_name", nullable = false)
    private String legalName;

    @Column(name = "trade_name")
    private String tradeName;

    @Column(name = "gstin")
    private String gstin;

    @Column(name = "pan")
    private String pan;

    @Column(name = "payment_terms")
    private String paymentTerms;

    @Column(name = "credit_days", nullable = false)
    private int creditDays = 0;

    @Column(name = "credit_limit", nullable = false)
    private BigDecimal creditLimit = BigDecimal.ZERO;

    @Column(name = "bank_name")
    private String bankName;

    @Column(name = "bank_account")
    private String bankAccount;

    @Column(name = "bank_ifsc")
    private String bankIfsc;

    @Column(name = "onboarding_status", nullable = false)
    private String onboardingStatus = "DRAFT";

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "core.master_status")
    private MasterStatus status = MasterStatus.ACTIVE;
}
