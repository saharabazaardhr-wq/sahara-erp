package in.saharabazaar.erp.receiving;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.receiving.dto.CreateGoodsReceiptRequest;
import in.saharabazaar.erp.receiving.dto.GoodsReceiptResponse;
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

/** Goods Receipt (GRN) API (Blueprint §4.5, §9). */
@RestController
@RequestMapping("/api/v1/goods-receipts")
public class GoodsReceiptController {

    private final GoodsReceiptService service;

    public GoodsReceiptController(GoodsReceiptService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_receiving.read')")
    public PageResponse<GoodsReceiptResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID poId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<GoodsReceipt> result = service.list(JwtClaims.companyId(jwt), status, poId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "documentDate")));
        return PageResponse.of(result, GoodsReceiptResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_receiving.read')")
    public GoodsReceiptResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return GoodsReceiptResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_receiving.write')")
    public ResponseEntity<GoodsReceiptResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateGoodsReceiptRequest request) {
        GoodsReceipt created = service.create(
                JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request, idempotencyKey);
        return ResponseEntity.created(URI.create("/api/v1/goods-receipts/" + created.getId()))
                .body(GoodsReceiptResponse.from(created));
    }

    /** Post accepted quantities into stock (§4.5). */
    @PostMapping("/{id}/post")
    @PreAuthorize("hasAuthority('SCOPE_receiving.post')")
    public GoodsReceiptResponse post(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return GoodsReceiptResponse.from(service.post(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }
}
