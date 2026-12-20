package in.saharabazaar.erp.returns;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.returns.dto.SaleReturnDtos.CreateSaleReturnRequest;
import in.saharabazaar.erp.returns.dto.SaleReturnDtos.SaleReturnResponse;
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

/** Sale returns / refunds API (Blueprint §4.9). */
@RestController
@RequestMapping("/api/v1/sale-returns")
public class SaleReturnController {

    private final SaleReturnService service;

    public SaleReturnController(SaleReturnService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_returns.read')")
    public PageResponse<SaleReturnResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<SaleReturn> result = service.list(JwtClaims.companyId(jwt),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "businessDate")));
        return PageResponse.of(result, SaleReturnResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_returns.read')")
    public SaleReturnResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return SaleReturnResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_returns.write')")
    public ResponseEntity<SaleReturnResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateSaleReturnRequest request) {
        SaleReturn created = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/sale-returns/" + created.getId()))
                .body(SaleReturnResponse.from(created));
    }

    /** Approve + refund + route returned stock by disposition (§4.9). */
    @PostMapping("/{id}/process")
    @PreAuthorize("hasAuthority('SCOPE_returns.approve')")
    public SaleReturnResponse process(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return SaleReturnResponse.from(service.process(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }
}
