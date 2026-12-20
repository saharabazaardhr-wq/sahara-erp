package in.saharabazaar.erp.payroll;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.payroll.PayrollDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Payroll + statutory API (Blueprint §8–9). HR-scoped (salary data restricted). */
@RestController
@RequestMapping("/api/v1")
public class PayrollController {

    private final PayrollService service;

    public PayrollController(PayrollService service) {
        this.service = service;
    }

    // ---- Salary structures ----
    @GetMapping("/salary-structures")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public List<SalaryStructureRow> listStructures(@AuthenticationPrincipal Jwt jwt) {
        return service.listStructures(JwtClaims.companyId(jwt)).stream().map(SalaryStructureRow::from).toList();
    }

    @PutMapping("/salary-structures")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public SalaryStructureRow upsertStructure(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpsertSalaryStructureRequest req) {
        return SalaryStructureRow.from(service.upsertStructure(JwtClaims.companyId(jwt), req));
    }

    // ---- Statutory ----
    @GetMapping("/statutory-config")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public StatutoryConfigRow statutory(@AuthenticationPrincipal Jwt jwt) {
        return StatutoryConfigRow.from(service.statutory(JwtClaims.companyId(jwt)));
    }

    // ---- Runs ----
    @GetMapping("/payroll-runs")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<RunRow> listRuns(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(
                service.listRuns(JwtClaims.companyId(jwt), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "periodCode"))),
                RunRow::from);
    }

    @PostMapping("/payroll-runs")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<RunRow> createRun(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateRunRequest req) {
        PayrollRun r = service.createRun(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/payroll-runs/" + r.getId())).body(RunRow.from(r));
    }

    @PostMapping("/payroll-runs/{id}/calculate")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public RunRow calculate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return RunRow.from(service.calculate(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }

    @GetMapping("/payroll-runs/{id}/lines")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public List<PayrollLineRow> runLines(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.runLines(JwtClaims.companyId(jwt), id).stream().map(PayrollLineRow::from).toList();
    }

    @PostMapping("/payroll-runs/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public RunRow setStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return RunRow.from(service.setStatus(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), status));
    }
}
