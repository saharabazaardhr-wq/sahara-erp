package in.saharabazaar.erp.compliance;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.compliance.ComplianceDtos.*;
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

/** Phase 5 API — Disciplinary, Grievance, POSH, Legal Compliance (Blueprint #16–18, #25–26).
 *  NOTE: POSH endpoints hold confidential data — restrict to a POSH committee role in Phase 8. */
@RestController
@RequestMapping("/api/v1")
public class ComplianceController {

    private final ComplianceService service;

    public ComplianceController(ComplianceService service) {
        this.service = service;
    }

    private PageRequest page(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    // ---- Disciplinary ----
    @GetMapping("/disciplinary-cases")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<DisciplinaryRow> listDisciplinary(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listDisciplinary(JwtClaims.companyId(jwt), page(page, size)), DisciplinaryRow::from);
    }

    @PostMapping("/disciplinary-cases")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<DisciplinaryRow> createDisciplinary(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateDisciplinaryRequest req) {
        DisciplinaryCase d = service.createDisciplinary(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/disciplinary-cases/" + d.getId())).body(DisciplinaryRow.from(d));
    }

    @PostMapping("/disciplinary-cases/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public DisciplinaryRow setDisciplinaryStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return DisciplinaryRow.from(service.setDisciplinaryStatus(JwtClaims.companyId(jwt), id, status));
    }

    // ---- Grievance ----
    @GetMapping("/grievances")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<GrievanceRow> listGrievances(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listGrievances(JwtClaims.companyId(jwt), page(page, size)), GrievanceRow::from);
    }

    @PostMapping("/grievances")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<GrievanceRow> createGrievance(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateGrievanceRequest req) {
        Grievance g = service.createGrievance(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/grievances/" + g.getId())).body(GrievanceRow.from(g));
    }

    @PostMapping("/grievances/{id}/resolve")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public GrievanceRow resolveGrievance(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody ResolveGrievanceRequest req) {
        return GrievanceRow.from(service.resolveGrievance(JwtClaims.companyId(jwt), id, req));
    }

    // ---- POSH (confidential — committee only) ----
    @GetMapping("/posh-cases")
    @PreAuthorize("hasAuthority('SCOPE_posh.access')")
    public PageResponse<PoshRow> listPosh(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listPosh(JwtClaims.companyId(jwt), page(page, size)), PoshRow::from);
    }

    @PostMapping("/posh-cases")
    @PreAuthorize("hasAuthority('SCOPE_posh.access')")
    public ResponseEntity<PoshRow> createPosh(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePoshRequest req) {
        PoshCase c = service.createPosh(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/posh-cases/" + c.getId())).body(PoshRow.from(c));
    }

    @PostMapping("/posh-cases/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_posh.access')")
    public PoshRow setPoshStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return PoshRow.from(service.setPoshStatus(JwtClaims.companyId(jwt), id, status));
    }

    // ---- Compliance obligations ----
    @GetMapping("/compliance-obligations")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<ObligationRow> listObligations(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(service.listObligations(JwtClaims.companyId(jwt), page(page, size)), ObligationRow::from);
    }

    @PostMapping("/compliance-obligations")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<ObligationRow> createObligation(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateObligationRequest req) {
        ComplianceObligation o = service.createObligation(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/compliance-obligations/" + o.getId())).body(ObligationRow.from(o));
    }

    @PostMapping("/compliance-obligations/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ObligationRow setObligationStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return ObligationRow.from(service.setObligationStatus(JwtClaims.companyId(jwt), id, status));
    }
}
