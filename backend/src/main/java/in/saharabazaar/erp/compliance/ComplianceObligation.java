package in.saharabazaar.erp.compliance;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Legal compliance obligation / calendar — hr.compliance_obligation (V022, Blueprint #25/#26). */
@Entity
@Table(schema = "hr", name = "compliance_obligation")
@Getter
@Setter
public class ComplianceObligation {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "law_name", nullable = false) private String lawName;
    @Column(name = "activity", nullable = false) private String activity;
    @Column(name = "frequency") private String frequency;
    @Column(name = "due_date") private LocalDate dueDate;
    @Column(name = "responsible") private String responsible;
    @Column(name = "status", nullable = false) private String status = "AMBER";
    @Column(name = "proof_url") private String proofUrl;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
