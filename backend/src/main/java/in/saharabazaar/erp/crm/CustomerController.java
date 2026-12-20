package in.saharabazaar.erp.crm;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.crm.dto.CustomerDtos.CreateCustomerRequest;
import in.saharabazaar.erp.crm.dto.CustomerDtos.CustomerResponse;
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
import java.util.UUID;

/** Customer API (Blueprint §4.10). */
@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_crm.read')")
    public PageResponse<CustomerResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Customer> result = service.list(JwtClaims.companyId(jwt), q,
                PageRequest.of(page, size, Sort.by("name")));
        return PageResponse.of(result, CustomerResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_crm.read')")
    public CustomerResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return CustomerResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_crm.write')")
    public ResponseEntity<CustomerResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCustomerRequest request) {
        Customer created = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/customers/" + created.getId()))
                .body(CustomerResponse.from(created));
    }
}
