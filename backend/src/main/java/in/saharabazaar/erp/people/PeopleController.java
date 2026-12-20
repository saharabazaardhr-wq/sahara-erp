package in.saharabazaar.erp.people;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.people.PeopleDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

/** Phase 4 API — Performance, Tasks, Training, Communication (Blueprint #13–15, #21). */
@RestController
@RequestMapping("/api/v1")
public class PeopleController {

    private final PeopleService service;

    public PeopleController(PeopleService service) {
        this.service = service;
    }

    private PageRequest page(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    // ---- KPI ----
    @GetMapping("/kpi-reviews")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<KpiRow> listKpis(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listKpis(JwtClaims.companyId(jwt), page(page, size)), KpiRow::from);
    }

    @PostMapping("/kpi-reviews")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<KpiRow> createKpi(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateKpiRequest req) {
        KpiReview k = service.createKpi(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/kpi-reviews/" + k.getId())).body(KpiRow.from(k));
    }

    @PostMapping("/kpi-reviews/{id}/finalize")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public KpiRow finalizeKpi(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return KpiRow.from(service.finalizeKpi(JwtClaims.companyId(jwt), id));
    }

    // ---- Tasks ----
    @GetMapping("/hr-tasks")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<TaskRow> listTasks(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listTasks(JwtClaims.companyId(jwt), page(page, size)), TaskRow::from);
    }

    @PostMapping("/hr-tasks")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<TaskRow> createTask(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateTaskRequest req) {
        HrTask t = service.createTask(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/hr-tasks/" + t.getId())).body(TaskRow.from(t));
    }

    @PostMapping("/hr-tasks/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public TaskRow setTaskStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return TaskRow.from(service.setTaskStatus(JwtClaims.companyId(jwt), id, status));
    }

    // ---- Training ----
    @GetMapping("/trainings")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<TrainingRow> listTrainings(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listTrainings(JwtClaims.companyId(jwt), page(page, size)), TrainingRow::from);
    }

    @PostMapping("/trainings")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<TrainingRow> createTraining(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateTrainingRequest req) {
        Training t = service.createTraining(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/trainings/" + t.getId())).body(TrainingRow.from(t));
    }

    @PostMapping("/trainings/{id}/complete")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public TrainingRow completeTraining(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return TrainingRow.from(service.completeTraining(JwtClaims.companyId(jwt), id));
    }

    // ---- Communication ----
    @GetMapping("/communications")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<CommRow> listComms(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listComms(JwtClaims.companyId(jwt), page(page, size)), CommRow::from);
    }

    @PostMapping("/communications")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<CommRow> createComm(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateCommRequest req) {
        Communication c = service.createComm(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/communications/" + c.getId())).body(CommRow.from(c));
    }
}
