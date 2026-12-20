package in.saharabazaar.erp.orders;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.orders.dto.OrderDtos.DeliveryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Delivery API — powers the rider (delivery) app (Blueprint §4.17). */
@RestController
@RequestMapping("/api/v1/deliveries")
public class DeliveryController {

    private final DeliveryService service;

    public DeliveryController(DeliveryService service) {
        this.service = service;
    }

    /** Rider's assignments. With mine=true, scoped to the calling rider. */
    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_deliveries.read')")
    public PageResponse<DeliveryResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID rider = mine ? JwtClaims.actorId(jwt) : null;
        Page<Delivery> result = service.list(JwtClaims.companyId(jwt), rider, status, PageRequest.of(page, size));
        return PageResponse.of(result, DeliveryResponse::from);
    }

    /** Update delivery status. Body: {"status":"DELIVERED","proofUrl":"..."}. */
    @PostMapping("/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_deliveries.update')")
    public DeliveryResponse updateStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                         @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null) throw new IllegalArgumentException("status is required");
        return DeliveryResponse.from(service.updateStatus(JwtClaims.companyId(jwt), id, status, body.get("proofUrl")));
    }
}
