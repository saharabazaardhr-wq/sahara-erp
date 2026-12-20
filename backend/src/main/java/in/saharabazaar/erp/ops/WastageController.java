package in.saharabazaar.erp.ops;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.ops.dto.OpsDtos.CreateWastageRequest;
import in.saharabazaar.erp.ops.dto.OpsDtos.WastageResponse;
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

/** Wastage / shrinkage API (Blueprint §4.13). */
@RestController
@RequestMapping("/api/v1/wastage")
public class WastageController {

    private final WastageService service;

    public WastageController(WastageService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_ops.read')")
    public PageResponse<WastageResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Wastage> result = service.list(JwtClaims.companyId(jwt),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.of(result, WastageResponse::from);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_ops.write')")
    public ResponseEntity<WastageResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateWastageRequest request) {
        Wastage w = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/wastage/" + w.getId())).body(WastageResponse.from(w));
    }

    /** Approve + post to stock (negative WASTAGE movement). */
    @PostMapping("/{id}/post")
    @PreAuthorize("hasAuthority('SCOPE_ops.approve')")
    public WastageResponse post(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return WastageResponse.from(service.post(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }
}
