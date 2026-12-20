package in.saharabazaar.erp.people;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Training record — hr.training (V021, Blueprint #15). */
@Entity
@Table(schema = "hr", name = "training")
@Getter
@Setter
public class Training {
    @Id @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "title", nullable = false) private String title;
    @Column(name = "training_type") private String trainingType;
    @Column(name = "employee_id") private UUID employeeId;
    @Column(name = "status", nullable = false) private String status = "ASSIGNED";
    @Column(name = "assigned_date") private LocalDate assignedDate;
    @Column(name = "completed_date") private LocalDate completedDate;
    @Column(name = "certificate_url") private String certificateUrl;
    @Column(name = "expiry_date") private LocalDate expiryDate;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
