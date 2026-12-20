package in.saharabazaar.erp.procurement;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.procurement.dto.CreatePurchaseOrderRequest;
import in.saharabazaar.erp.procurement.dto.PurchaseOrderResponse;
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

/** Purchase Order API (Blueprint §4.4, §9). Writes carry an Idempotency-Key. */
@RestController
@RequestMapping("/api/v1/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService service;

    public PurchaseOrderController(PurchaseOrderService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_procurement.read')")
    public PageResponse<PurchaseOrderResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<PurchaseOrder> result = service.list(JwtClaims.companyId(jwt), status, supplierId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "documentDate")));
        return PageResponse.of(result, PurchaseOrderResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_procurement.read')")
    public PurchaseOrderResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return PurchaseOrderResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_procurement.write')")
    public ResponseEntity<PurchaseOrderResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreatePurchaseOrderRequest request) {
        PurchaseOrder created = service.create(
                JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request, idempotencyKey);
        return ResponseEntity.created(URI.create("/api/v1/purchase-orders/" + created.getId()))
                .body(PurchaseOrderResponse.from(created));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('SCOPE_procurement.approve')")
    public PurchaseOrderResponse approve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return PurchaseOrderResponse.from(service.approve(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }

    /** Generic status transition. Body: {"status":"SENT"}. */
    @PostMapping("/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_procurement.write')")
    public PurchaseOrderResponse transition(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null) throw new IllegalArgumentException("status is required");
        return PurchaseOrderResponse.from(
                service.transition(JwtClaims.companyId(jwt), id, status, JwtClaims.actorId(jwt)));
    }
}
