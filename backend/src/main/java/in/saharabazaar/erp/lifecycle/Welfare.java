package in.saharabazaar.erp.lifecycle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Staff welfare / recognition — hr.welfare (V023, Blueprint #28). */
@Entity @Table(schema = "hr", name = "welfare") @Getter @Setter
public class Welfare {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "employee_id") private UUID employeeId;
    @Column(name = "benefit_type", nullable = false) private String benefitType;
    @Column(name = "description") private String description;
    @Column(name = "benefit_date") private LocalDate benefitDate;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
