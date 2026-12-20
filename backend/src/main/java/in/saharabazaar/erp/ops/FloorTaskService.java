package in.saharabazaar.erp.ops;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.ops.dto.OpsDtos.CreateTaskRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class FloorTaskService {

    private final FloorTaskRepository repository;

    public FloorTaskService(FloorTaskRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<FloorTask> list(UUID companyId, UUID storeId, String status, UUID assignedTo, Pageable pageable) {
        return repository.search(companyId, storeId, status, assignedTo, pageable);
    }

    @Transactional(readOnly = true)
    public FloorTask get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Task not found: " + id));
    }

    @Transactional
    public FloorTask create(UUID companyId, UUID actorId, CreateTaskRequest req) {
        FloorTask t = new FloorTask();
        t.setCompanyId(companyId);
        t.setStoreId(req.storeId());
        t.setTaskType(req.taskType());
        t.setTitle(req.title());
        t.setDetail(req.detail());
        t.setProductId(req.productId());
        t.setLocationId(req.locationId());
        if (req.priority() != null) t.setPriority(req.priority());
        t.setRequiresEvidence(req.requiresEvidence());
        t.setAssignedTo(req.assignedTo());
        t.setStatus("OPEN");
        t.setCreatedBy(actorId);
        t.setUpdatedBy(actorId);
        return repository.save(t);
    }

    /** Lifecycle transitions: ACCEPT, START, COMPLETE, VERIFY, CANCEL (§4.11). */
    @Transactional
    public FloorTask transition(UUID companyId, UUID id, String action, UUID actorId) {
        FloorTask t = get(companyId, id);
        Instant now = Instant.now();
        switch (action) {
            case "ACCEPT"   -> { t.setStatus("ACCEPTED");   t.setAcceptedAt(now); if (t.getAssignedTo() == null) t.setAssignedTo(actorId); }
            case "START"    -> { t.setStatus("IN_PROGRESS"); t.setStartedAt(now); }
            case "COMPLETE" -> { t.setStatus("COMPLETED");  t.setCompletedAt(now); }
            case "VERIFY"   -> { t.setStatus("VERIFIED");   t.setVerifiedBy(actorId); t.setVerifiedAt(now); }
            case "CANCEL"   -> t.setStatus("CANCELLED");
            default -> throw new IllegalArgumentException("Unknown task action: " + action);
        }
        t.setUpdatedBy(actorId);
        return repository.save(t);
    }
}
