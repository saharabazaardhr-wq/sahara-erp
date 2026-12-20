package in.saharabazaar.erp.lifecycle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Promotion / transfer — hr.promotion_transfer (V023, Blueprint #22). */
@Entity @Table(schema = "hr", name = "promotion_transfer") @Getter @Setter
public class PromotionTransfer {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "employee_id", nullable = false) private UUID employeeId;
    @Column(name = "change_type", nullable = false) private String changeType;
    @Column(name = "from_value") private String fromValue;
    @Column(name = "to_value") private String toValue;
    @Column(name = "effective_date") private LocalDate effectiveDate;
    @Column(name = "status", nullable = false) private String status = "PENDING";
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
