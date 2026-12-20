package in.saharabazaar.erp.admin;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Audit log row — audit.audit_log (V001). jsonb/inet columns are left unmapped. */
@Entity
@Table(schema = "audit", name = "audit_log")
@Getter
@Setter
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false, nullable = false)
    private Long id;
    @Column(name = "company_id") private UUID companyId;
    @Column(name = "actor_user_id") private UUID actorUserId;
    @Column(name = "action", nullable = false) private String action;
    @Column(name = "object_type", nullable = false) private String objectType;
    @Column(name = "object_id") private String objectId;
    @Column(name = "reason") private String reason;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
