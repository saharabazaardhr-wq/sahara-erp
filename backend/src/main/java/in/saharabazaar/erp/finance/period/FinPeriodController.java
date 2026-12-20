package in.saharabazaar.erp.finance.period;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.NotFoundException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Financial period lock / year-end (F1 #7). */
@RestController
@RequestMapping("/api/v1/periods")
public class FinPeriodController {

    private final FinPeriodRepository periods;

    public FinPeriodController(FinPeriodRepository periods) { this.periods = periods; }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<FinPeriod> list(@AuthenticationPrincipal Jwt jwt) {
        return periods.findByCompanyIdOrderByStartDateDesc(JwtClaims.companyId(jwt));
    }

    public record CreatePeriodReq(String code, LocalDate startDate, LocalDate endDate) {}
    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public FinPeriod create(@AuthenticationPrincipal Jwt jwt, @RequestBody CreatePeriodReq r) {
        FinPeriod p = new FinPeriod();
        p.setId(UUID.randomUUID());
        p.setCompanyId(JwtClaims.companyId(jwt));
        p.setCode(r.code());
        p.setStartDate(r.startDate());
        p.setEndDate(r.endDate());
        p.setStatus("OPEN");
        return periods.save(p);
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAuthority('SCOPE_finance.post')")
    public FinPeriod close(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        FinPeriod p = periods.findByIdAndCompanyId(id, JwtClaims.companyId(jwt))
                .orElseThrow(() -> new NotFoundException("Period not found: " + id));
        p.setStatus("LOCKED");
        return periods.save(p);
    }

    @PostMapping("/{id}/reopen")
    @PreAuthorize("hasAuthority('SCOPE_finance.post')")
    public FinPeriod reopen(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                            @RequestBody(required = false) Map<String, String> body) {
        FinPeriod p = periods.findByIdAndCompanyId(id, JwtClaims.companyId(jwt))
                .orElseThrow(() -> new NotFoundException("Period not found: " + id));
        p.setStatus("OPEN");
        p.setReopenReason(body != null ? body.get("reason") : null);
        return periods.save(p);
    }
}
