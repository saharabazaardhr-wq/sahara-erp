package in.saharabazaar.erp.compliance;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Disciplinary case — hr.disciplinary_case (V022, Blueprint #16). */
@Entity
@Table(schema = "hr", name = "disciplinary_case")
@Getter
@Setter
public class DisciplinaryCase {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "employee_id", nullable = false) private UUID employeeId;
    @Column(name = "incident_type", nullable = false) private String incidentType;
    @Column(name = "description") private String description;
    @Column(name = "action_taken") private String actionTaken;
    @Column(name = "status", nullable = false) private String status = "OPEN";
    @Column(name = "opened_at") private LocalDate openedAt;
    @Column(name = "closed_at") private LocalDate closedAt;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
