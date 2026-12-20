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
import java.util.UUID;

/** Advances / loans + reimbursements API (Blueprint §11–12). */
@RestController
@RequestMapping("/api/v1")
public class BenefitsController {

    private final BenefitsService service;

    public BenefitsController(BenefitsService service) {
        this.service = service;
    }

    private PageRequest page(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    // ---- Advances ----
    @GetMapping("/advances")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<AdvanceRow> listAdvances(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listAdvances(JwtClaims.companyId(jwt), page(page, size)), AdvanceRow::from);
    }

    @PostMapping("/advances")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<AdvanceRow> createAdvance(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateAdvanceRequest req) {
        StaffAdvance a = service.createAdvance(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/advances/" + a.getId())).body(AdvanceRow.from(a));
    }

    @PostMapping("/advances/{id}/decide")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public AdvanceRow decideAdvance(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return AdvanceRow.from(service.decideAdvance(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), status));
    }

    @PostMapping("/advances/{id}/recover")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public AdvanceRow recover(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody RecoverRequest req) {
        return AdvanceRow.from(service.recover(JwtClaims.companyId(jwt), id, req.amount()));
    }

    // ---- Reimbursements ----
    @GetMapping("/reimbursements")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<ReimbursementRow> listReimbursements(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listReimbursements(JwtClaims.companyId(jwt), page(page, size)), ReimbursementRow::from);
    }

    @PostMapping("/reimbursements")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<ReimbursementRow> createReimbursement(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateReimbursementRequest req) {
        Reimbursement r = service.createReimbursement(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/reimbursements/" + r.getId())).body(ReimbursementRow.from(r));
    }

    @PostMapping("/reimbursements/{id}/decide")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ReimbursementRow decideReimbursement(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return ReimbursementRow.from(service.decideReimbursement(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), status));
    }
}
