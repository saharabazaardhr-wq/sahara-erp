package in.saharabazaar.erp.ops;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.ops.dto.OpsDtos.CreateTaskRequest;
import in.saharabazaar.erp.ops.dto.OpsDtos.TaskResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

/** Store floor tasks API (Blueprint §4.11). */
@RestController
@RequestMapping("/api/v1/tasks")
public class FloorTaskController {

    private final FloorTaskService service;

    public FloorTaskController(FloorTaskService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_ops.read')")
    public PageResponse<TaskResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID assignedTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<FloorTask> result = service.list(JwtClaims.companyId(jwt), storeId, status, assignedTo,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.of(result, TaskResponse::from);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_ops.write')")
    public ResponseEntity<TaskResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTaskRequest request) {
        FloorTask t = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/tasks/" + t.getId())).body(TaskResponse.from(t));
    }

    /** Lifecycle action. Body: {"action":"START"}. */
    @PostMapping("/{id}/action")
    @PreAuthorize("hasAuthority('SCOPE_ops.write')")
    public TaskResponse action(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                               @RequestBody Map<String, String> body) {
        String action = body.get("action");
        if (action == null) throw new IllegalArgumentException("action is required");
        return TaskResponse.from(service.transition(JwtClaims.companyId(jwt), id, action, JwtClaims.actorId(jwt)));
    }
}
