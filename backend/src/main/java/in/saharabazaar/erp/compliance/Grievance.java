package in.saharabazaar.erp.compliance;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

/** Grievance — hr.grievance (V022, Blueprint #17). */
@Entity
@Table(schema = "hr", name = "grievance")
@Getter
@Setter
public class Grievance {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "employee_id") private UUID employeeId;
    @Column(name = "category", nullable = false) private String category;
    @Column(name = "description") private String description;
    @Column(name = "is_confidential", nullable = false) private boolean confidential = false;
    @Column(name = "status", nullable = false) private String status = "OPEN";
    @Column(name = "resolution") private String resolution;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
