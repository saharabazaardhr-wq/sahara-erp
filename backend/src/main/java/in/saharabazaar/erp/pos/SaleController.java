package in.saharabazaar.erp.pos;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.pos.dto.CreateSaleRequest;
import in.saharabazaar.erp.pos.dto.SaleResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

/** POS sales API (Blueprint §4.7, §11.1). */
@RestController
@RequestMapping("/api/v1/sales")
public class SaleController {

    private final SaleService service;

    public SaleController(SaleService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_pos.read')")
    public SaleResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return SaleResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    /**
     * Checkout. The cashier is the token subject. transaction_uuid makes this
     * idempotent: a resynced offline bill returns the already-posted sale (§11.1).
     */
    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_pos.sell')")
    public ResponseEntity<SaleResponse> checkout(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateSaleRequest request) {
        Sale sale = service.checkout(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/sales/" + sale.getId()))
                .body(SaleResponse.from(sale));
    }
}
