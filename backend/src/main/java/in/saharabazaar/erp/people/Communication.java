package in.saharabazaar.erp.people;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

/** Notice / circular — hr.communication (V021, Blueprint #21). */
@Entity
@Table(schema = "hr", name = "communication")
@Getter
@Setter
public class Communication {
    @Id @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "title", nullable = false) private String title;
    @Column(name = "body") private String body;
    @Column(name = "audience", nullable = false) private String audience = "ALL";
    @Column(name = "created_by") private UUID createdBy;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
