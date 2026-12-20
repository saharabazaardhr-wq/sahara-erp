package in.saharabazaar.erp.suppliers;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.suppliers.dto.CreateSupplierRequest;
import in.saharabazaar.erp.suppliers.dto.SupplierResponse;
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

/** Supplier API (Blueprint §4.3, §9). */
@RestController
@RequestMapping("/api/v1/suppliers")
public class SupplierController {

    private final SupplierService service;

    public SupplierController(SupplierService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_suppliers.read')")
    public PageResponse<SupplierResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Supplier> result = service.list(JwtClaims.companyId(jwt), q,
                PageRequest.of(page, size, Sort.by("legalName")));
        return PageResponse.of(result, SupplierResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_suppliers.read')")
    public SupplierResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return SupplierResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_suppliers.write')")
    public ResponseEntity<SupplierResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateSupplierRequest request) {
        Supplier created = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/suppliers/" + created.getId()))
                .body(SupplierResponse.from(created));
    }

    /** Onboarding approval workflow. Body: {"onboardingStatus":"APPROVED"}. */
    @PostMapping("/{id}/onboarding-status")
    @PreAuthorize("hasAuthority('SCOPE_suppliers.approve')")
    public SupplierResponse setOnboarding(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestBody Map<String, String> body) {
        String status = body.get("onboardingStatus");
        if (status == null) throw new IllegalArgumentException("onboardingStatus is required");
        return SupplierResponse.from(
                service.setOnboardingStatus(JwtClaims.companyId(jwt), id, status, JwtClaims.actorId(jwt)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_suppliers.write')")
    public SupplierResponse deactivate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return SupplierResponse.from(service.deactivate(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }
}
