package in.saharabazaar.erp.lifecycle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Asset / uniform — hr.asset (V023, Blueprint #27). */
@Entity @Table(schema = "hr", name = "asset") @Getter @Setter
public class Asset {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "asset_type", nullable = false) private String assetType;
    @Column(name = "code") private String code;
    @Column(name = "assigned_to") private UUID assignedTo;
    @Column(name = "issue_date") private LocalDate issueDate;
    @Column(name = "return_date") private LocalDate returnDate;
    @Column(name = "status", nullable = false) private String status = "ISSUED";
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
