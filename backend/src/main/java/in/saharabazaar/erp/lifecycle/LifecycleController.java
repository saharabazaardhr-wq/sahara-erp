package in.saharabazaar.erp.lifecycle;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.lifecycle.LifecycleDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

/** Phase 6 API — Contractor, Promotion/Transfer, Exit & F&F, Assets, Welfare. */
@RestController
@RequestMapping("/api/v1")
public class LifecycleController {

    private final LifecycleService service;

    public LifecycleController(LifecycleService service) {
        this.service = service;
    }

    private PageRequest page(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    // ---- Contractor ----
    @GetMapping("/contractors")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<ContractorRow> listContractors(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listContractors(JwtClaims.companyId(jwt), page(page, size)), ContractorRow::from);
    }

    @PostMapping("/contractors")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<ContractorRow> createContractor(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateContractorRequest req) {
        Contractor c = service.createContractor(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/contractors/" + c.getId())).body(ContractorRow.from(c));
    }

    @PostMapping("/contractors/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ContractorRow setContractorStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return ContractorRow.from(service.setContractorStatus(JwtClaims.companyId(jwt), id, status));
    }

    // ---- Promotion / transfer ----
    @GetMapping("/promotion-transfers")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<PtRow> listPts(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listPts(JwtClaims.companyId(jwt), page(page, size)), PtRow::from);
    }

    @PostMapping("/promotion-transfers")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<PtRow> createPt(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePtRequest req) {
        PromotionTransfer pt = service.createPt(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/promotion-transfers/" + pt.getId())).body(PtRow.from(pt));
    }

    @PostMapping("/promotion-transfers/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public PtRow setPtStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return PtRow.from(service.setPtStatus(JwtClaims.companyId(jwt), id, status));
    }

    // ---- Exit & F&F ----
    @GetMapping("/exits")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<ExitRow> listExits(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listExits(JwtClaims.companyId(jwt), page(page, size)), ExitRow::from);
    }

    @PostMapping("/exits")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<ExitRow> createExit(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateExitRequest req) {
        ExitRecord e = service.createExit(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/exits/" + e.getId())).body(ExitRow.from(e));
    }

    @PostMapping("/exits/{id}/settle")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ExitRow settleExit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody SettleRequest req) {
        return ExitRow.from(service.settleExit(JwtClaims.companyId(jwt), id, req));
    }

    @PostMapping("/exits/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ExitRow setExitStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return ExitRow.from(service.setExitStatus(JwtClaims.companyId(jwt), id, status));
    }

    // ---- Assets ----
    @GetMapping("/assets")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<AssetRow> listAssets(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listAssets(JwtClaims.companyId(jwt), page(page, size)), AssetRow::from);
    }

    @PostMapping("/assets")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<AssetRow> createAsset(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateAssetRequest req) {
        Asset a = service.createAsset(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/assets/" + a.getId())).body(AssetRow.from(a));
    }

    @PostMapping("/assets/{id}/return")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public AssetRow returnAsset(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return AssetRow.from(service.returnAsset(JwtClaims.companyId(jwt), id));
    }

    // ---- Welfare ----
    @GetMapping("/welfare")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<WelfareRow> listWelfare(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listWelfare(JwtClaims.companyId(jwt), page(page, size)), WelfareRow::from);
    }

    @PostMapping("/welfare")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<WelfareRow> createWelfare(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateWelfareRequest req) {
        Welfare w = service.createWelfare(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/welfare/" + w.getId())).body(WelfareRow.from(w));
    }
}
