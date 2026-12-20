package in.saharabazaar.erp.dashboard;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.dashboard.DashboardDtos.DashboardSummary;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** HR/CEO dashboard + MIS summary (Blueprint #01, #30). */
@RestController
@RequestMapping("/api/v1")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/hr/dashboard")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public DashboardSummary dashboard(@AuthenticationPrincipal Jwt jwt) {
        return service.summary(JwtClaims.companyId(jwt));
    }
}
