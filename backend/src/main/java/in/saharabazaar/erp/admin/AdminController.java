package in.saharabazaar.erp.admin;

import in.saharabazaar.erp.admin.AdminDtos.*;
import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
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

/** Phase 8 admin API — users/roles, companies, audit. Owner-only (admin.manage). */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    // ---- Users & roles ----
    @GetMapping("/users")
    @PreAuthorize("hasAuthority('SCOPE_admin.manage')")
    public List<UserRow> listUsers(@AuthenticationPrincipal Jwt jwt) {
        return service.listUsers(JwtClaims.companyId(jwt)).stream().map(UserRow::from).toList();
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('SCOPE_admin.manage')")
    public ResponseEntity<UserRow> createUser(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateUserRequest req) {
        UserRow row = UserRow.from(service.createUser(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req));
        return ResponseEntity.created(URI.create("/api/v1/admin/users/" + row.id())).body(row);
    }

    @PostMapping("/users/{id}/active")
    @PreAuthorize("hasAuthority('SCOPE_admin.manage')")
    public UserRow setActive(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam boolean active) {
        return UserRow.from(service.setActive(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), active));
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('SCOPE_admin.manage')")
    public List<String> roles() {
        return Roles.BUNDLES.keySet().stream().sorted().toList();
    }

    // ---- Companies (multi-entity) ----
    @GetMapping("/companies")
    @PreAuthorize("hasAuthority('SCOPE_admin.manage')")
    public List<CompanyRow> listCompanies() {
        return service.listCompanies().stream().map(CompanyRow::from).toList();
    }

    @PostMapping("/companies")
    @PreAuthorize("hasAuthority('SCOPE_admin.manage')")
    public ResponseEntity<CompanyRow> createCompany(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateCompanyRequest req) {
        Company c = service.createCompany(JwtClaims.actorId(jwt), JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/admin/companies/" + c.getId())).body(CompanyRow.from(c));
    }

    // ---- Audit ----
    @GetMapping("/audit-logs")
    @PreAuthorize("hasAuthority('SCOPE_admin.manage')")
    public PageResponse<AuditRow> listAudit(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(
                service.listAudit(JwtClaims.companyId(jwt), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))),
                AuditRow::from);
    }
}
