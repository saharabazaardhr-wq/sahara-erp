package in.saharabazaar.erp.pricing;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.pricing.dto.CreatePromotionRequest;
import in.saharabazaar.erp.pricing.dto.PromotionResponse;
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
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Promotions API (Blueprint §4.8, §9). */
@RestController
@RequestMapping("/api/v1/promotions")
public class PromotionController {

    private final PromotionService service;

    public PromotionController(PromotionService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_pricing.read')")
    public PageResponse<PromotionResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Promotion> result = service.list(JwtClaims.companyId(jwt),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "startAt")));
        return PageResponse.of(result, PromotionResponse::from);
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('SCOPE_pricing.read')")
    public List<PromotionResponse> active(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Instant at) {
        return service.active(JwtClaims.companyId(jwt), at).stream().map(PromotionResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_pricing.read')")
    public PromotionResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return PromotionResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_pricing.write')")
    public ResponseEntity<PromotionResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreatePromotionRequest request) {
        Promotion created = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/promotions/" + created.getId()))
                .body(PromotionResponse.from(created));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('SCOPE_pricing.approve')")
    public PromotionResponse activate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return PromotionResponse.from(service.activate(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }

    @PostMapping("/{id}/pause")
    @PreAuthorize("hasAuthority('SCOPE_pricing.write')")
    public PromotionResponse pause(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return PromotionResponse.from(service.pause(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }
}
