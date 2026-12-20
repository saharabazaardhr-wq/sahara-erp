package in.saharabazaar.erp.lifecycle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Contractor / agency — hr.contractor (V023, Blueprint #20). */
@Entity @Table(schema = "hr", name = "contractor") @Getter @Setter
public class Contractor {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "agency_name", nullable = false) private String agencyName;
    @Column(name = "service_type") private String serviceType;
    @Column(name = "contact") private String contact;
    @Column(name = "license_no") private String licenseNo;
    @Column(name = "pf_compliant", nullable = false) private boolean pfCompliant = false;
    @Column(name = "esi_compliant", nullable = false) private boolean esiCompliant = false;
    @Column(name = "contract_end") private LocalDate contractEnd;
    @Column(name = "status", nullable = false) private String status = "ACTIVE";
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
