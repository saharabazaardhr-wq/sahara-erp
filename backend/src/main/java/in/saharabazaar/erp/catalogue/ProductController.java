package in.saharabazaar.erp.catalogue;

import in.saharabazaar.erp.catalogue.dto.CreateProductRequest;
import in.saharabazaar.erp.catalogue.dto.ProductResponse;
import in.saharabazaar.erp.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

/**
 * Catalogue API — products (Blueprint §4.1, §9).
 * Company scope and actor identity are read from the OAuth2 JWT claims
 * (company_id, sub). Scoped permissions enforced via @PreAuthorize.
 */
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_catalogue.read')")
    public PageResponse<ProductResponse> list(
            @AuthenticationPrincipalJwt Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Product> result = service.list(companyId(jwt), q,
                PageRequest.of(page, size, Sort.by("name")));
        return PageResponse.of(result, ProductResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_catalogue.read')")
    public ProductResponse get(@AuthenticationPrincipalJwt Jwt jwt, @PathVariable UUID id) {
        return ProductResponse.from(service.get(companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_catalogue.write')")
    public org.springframework.http.ResponseEntity<ProductResponse> create(
            @AuthenticationPrincipalJwt Jwt jwt,
            @Valid @RequestBody CreateProductRequest request) {
        Product created = service.create(companyId(jwt), actorId(jwt), request);
        return org.springframework.http.ResponseEntity
                .created(URI.create("/api/v1/products/" + created.getId()))
                .body(ProductResponse.from(created));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAuthority('SCOPE_catalogue.write')")
    public ProductResponse deactivate(@AuthenticationPrincipalJwt Jwt jwt, @PathVariable UUID id) {
        return ProductResponse.from(service.deactivate(companyId(jwt), id, actorId(jwt)));
    }

    private UUID companyId(Jwt jwt) {
        String c = jwt.getClaimAsString("company_id");
        if (c == null) throw new IllegalArgumentException("Token missing company_id claim");
        return UUID.fromString(c);
    }

    private UUID actorId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    /** Alias for @AuthenticationPrincipal to keep handler signatures concise. */
    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
    @java.lang.annotation.Target(java.lang.annotation.ElementType.PARAMETER)
    @org.springframework.security.core.annotation.AuthenticationPrincipal
    public @interface AuthenticationPrincipalJwt {}
}
