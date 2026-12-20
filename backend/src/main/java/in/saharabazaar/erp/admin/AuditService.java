package in.saharabazaar.erp.admin;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Writes audit entries in their OWN transaction so an audit failure can never
 * roll back or break the business operation that triggered it.
 */
@Service
public class AuditService {

    private final AuditLogRepository audits;

    public AuditService(AuditLogRepository audits) {
        this.audits = audits;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID companyId, UUID actorId, String action, String objectType, String objectId, String reason) {
        AuditLog a = new AuditLog();
        a.setCompanyId(companyId);
        a.setActorUserId(actorId);
        a.setAction(action);
        a.setObjectType(objectType);
        a.setObjectId(objectId);
        a.setReason(reason);
        audits.save(a);
    }
}
