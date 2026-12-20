package in.saharabazaar.erp.analytics;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** MIS / analytics & anomaly API (Blueprint §4.18, §13). All read-only reporting. */
@RestController
@RequestMapping("/api/v1")
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/reports/daily-sales")
    @PreAuthorize("hasAuthority('SCOPE_reports.read')")
    public List<Map<String, Object>> dailySales(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return service.dailySales(JwtClaims.companyId(jwt), storeId, from, to);
    }

    @GetMapping("/reports/category-margin")
    @PreAuthorize("hasAuthority('SCOPE_reports.read')")
    public List<Map<String, Object>> categoryMargin(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return service.categoryMargin(JwtClaims.companyId(jwt), from, to);
    }

    @GetMapping("/reports/supplier-ageing")
    @PreAuthorize("hasAuthority('SCOPE_reports.read')")
    public List<Map<String, Object>> supplierAgeing(@AuthenticationPrincipal Jwt jwt) {
        return service.supplierAgeing(JwtClaims.companyId(jwt));
    }

    @GetMapping("/reports/near-expiry")
    @PreAuthorize("hasAuthority('SCOPE_reports.read')")
    public List<Map<String, Object>> nearExpiry(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID storeId) {
        return service.nearExpiry(JwtClaims.companyId(jwt), storeId);
    }

    public record AnomalyResponse(UUID id, String signalType, String severity, String detail,
                                  String status, java.time.Instant dataAsOf) {
        static AnomalyResponse from(AnomalyEvent a) {
            return new AnomalyResponse(a.getId(), a.getSignalType(), a.getSeverity(), a.getDetail(),
                    a.getStatus(), a.getDataAsOf());
        }
    }

    @GetMapping("/anomalies")
    @PreAuthorize("hasAuthority('SCOPE_reports.read')")
    public PageResponse<AnomalyResponse> anomalies(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(
                service.anomalies(JwtClaims.companyId(jwt), status, PageRequest.of(page, size)),
                AnomalyResponse::from);
    }

    /** Review an anomaly. Body: {"status":"DISMISSED"}. */
    @PostMapping("/anomalies/{id}/review")
    @PreAuthorize("hasAuthority('SCOPE_reports.review')")
    public AnomalyResponse review(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                  @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null) throw new IllegalArgumentException("status is required");
        return AnomalyResponse.from(service.review(JwtClaims.companyId(jwt), id, status, JwtClaims.actorId(jwt)));
    }
}
