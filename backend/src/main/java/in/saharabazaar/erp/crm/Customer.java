package in.saharabazaar.erp.crm;

import in.saharabazaar.erp.common.BaseEntity;
import in.saharabazaar.erp.common.MasterStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/** Customer — maps to crm.customer (V009, §4.10). Anonymous checkout stays possible (customer optional). */
@Entity
@Table(schema = "crm", name = "customer")
@Getter
@Setter
public class Customer extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "mobile")
    private String mobile;

    @Column(name = "email")
    private String email;

    @Column(name = "name")
    private String name;

    @Column(name = "segment_code")
    private String segmentCode;

    @Column(name = "consent_at")
    private Instant consentAt;

    @Column(name = "consent_source")
    private String consentSource;

    @Column(name = "is_anonymized", nullable = false)
    private boolean anonymized = false;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "core.master_status")
    private MasterStatus status = MasterStatus.ACTIVE;
}
