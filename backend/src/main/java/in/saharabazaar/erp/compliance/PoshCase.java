package in.saharabazaar.erp.compliance;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** POSH case (CONFIDENTIAL) — hr.posh_case (V022, Blueprint #18). */
@Entity
@Table(schema = "hr", name = "posh_case")
@Getter
@Setter
public class PoshCase {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "complaint_no", nullable = false) private String complaintNo;
    @Column(name = "summary") private String summary;
    @Column(name = "status", nullable = false) private String status = "REGISTERED";
    @Column(name = "reported_at") private LocalDate reportedAt;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
