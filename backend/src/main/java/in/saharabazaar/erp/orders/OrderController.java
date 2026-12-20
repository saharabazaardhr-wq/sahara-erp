package in.saharabazaar.erp.orders;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.orders.dto.OrderDtos.*;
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

/** Orders API (Blueprint §4.17). */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_orders.read')")
    public PageResponse<OrderResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<CustomerOrder> result = service.list(JwtClaims.companyId(jwt), status, customerId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "orderDate")));
        return PageResponse.of(result, OrderResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_orders.read')")
    public OrderResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return OrderResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_orders.write')")
    public ResponseEntity<OrderResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idemKey,
            @Valid @RequestBody CreateOrderRequest request) {
        CustomerOrder o = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request, idemKey);
        return ResponseEntity.created(URI.create("/api/v1/orders/" + o.getId())).body(OrderResponse.from(o));
    }

    @PostMapping("/{id}/pick")
    @PreAuthorize("hasAuthority('SCOPE_orders.fulfil')")
    public OrderResponse pick(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return OrderResponse.from(service.transition(JwtClaims.companyId(jwt), id, "PICKING", JwtClaims.actorId(jwt)));
    }

    @PostMapping("/{id}/pack")
    @PreAuthorize("hasAuthority('SCOPE_orders.fulfil')")
    public OrderResponse pack(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return OrderResponse.from(service.transition(JwtClaims.companyId(jwt), id, "PACKED", JwtClaims.actorId(jwt)));
    }

    @PostMapping("/{id}/dispatch")
    @PreAuthorize("hasAuthority('SCOPE_orders.fulfil')")
    public OrderResponse dispatch(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return OrderResponse.from(service.dispatch(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('SCOPE_orders.write')")
    public OrderResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return OrderResponse.from(service.cancel(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }

    @PostMapping("/{id}/assign-rider")
    @PreAuthorize("hasAuthority('SCOPE_orders.fulfil')")
    public DeliveryResponse assignRider(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                        @Valid @RequestBody AssignRiderRequest req) {
        return DeliveryResponse.from(service.assignRider(JwtClaims.companyId(jwt), id, req.riderId()));
    }
}
