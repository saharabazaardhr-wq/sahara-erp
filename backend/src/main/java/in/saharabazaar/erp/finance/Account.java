package in.saharabazaar.erp.finance;

import in.saharabazaar.erp.common.BaseEntity;
import in.saharabazaar.erp.common.MasterStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/** Chart-of-accounts node — maps to fin.account (V011, §4.14). */
@Entity
@Table(schema = "fin", name = "account")
@Getter
@Setter
public class Account extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "code", nullable = false)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    // ASSET, LIABILITY, EQUITY, INCOME, EXPENSE
    @Column(name = "account_type", nullable = false)
    private String accountType;

    @Column(name = "parent_id")
    private UUID parentId;

    @Column(name = "is_postable", nullable = false)
    private boolean postable = true;

    @Column(name = "currency", nullable = false)
    private String currency = "INR";

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "core.master_status")
    private MasterStatus status = MasterStatus.ACTIVE;
}
