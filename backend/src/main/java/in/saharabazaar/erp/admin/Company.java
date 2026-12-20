package in.saharabazaar.erp.admin;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Company / legal entity — core.company (V001). Multi-entity support. */
@Entity
@Table(schema = "core", name = "company")
@Getter
@Setter
public class Company extends BaseEntity {
    @Column(name = "code", nullable = false) private String code;
    @Column(name = "legal_name", nullable = false) private String legalName;
    @Column(name = "trade_name") private String tradeName;
    @Column(name = "gstin") private String gstin;
    @Column(name = "pan") private String pan;
}
