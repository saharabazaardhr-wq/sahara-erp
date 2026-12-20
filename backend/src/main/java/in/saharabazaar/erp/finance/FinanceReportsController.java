package in.saharabazaar.erp.finance;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.finance.FinanceReportDtos.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Finance reports: GL, Trial Balance, P&L, Balance Sheet, Dashboard, AR/AP. */
@RestController
@RequestMapping("/api/v1/finance")
public class FinanceReportsController {

    private final FinanceReportsService service;

    public FinanceReportsController(FinanceReportsService service) {
        this.service = service;
    }

    private static LocalDate orToday(LocalDate d) { return d != null ? d : LocalDate.now(); }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public Dashboard dashboard(@AuthenticationPrincipal Jwt jwt) {
        return service.dashboard(JwtClaims.companyId(jwt));
    }

    @GetMapping("/trial-balance")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public TrialBalance trialBalance(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return service.trialBalance(JwtClaims.companyId(jwt), orToday(asOf));
    }

    @GetMapping("/general-ledger")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public Ledger generalLedger(@AuthenticationPrincipal Jwt jwt,
            @RequestParam UUID accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate f = from != null ? from : LocalDate.now().withDayOfMonth(1).minusMonths(12);
        return service.generalLedger(JwtClaims.companyId(jwt), accountId, f, orToday(to));
    }

    @GetMapping("/pnl")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public ProfitAndLoss pnl(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate f = from != null ? from : LocalDate.now().withDayOfMonth(1);
        return service.profitAndLoss(JwtClaims.companyId(jwt), f, orToday(to));
    }

    @GetMapping("/balance-sheet")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public BalanceSheet balanceSheet(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return service.balanceSheet(JwtClaims.companyId(jwt), orToday(asOf));
    }

    @GetMapping("/receivables")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<PartyRow> receivables(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return service.partyBalances(JwtClaims.companyId(jwt), "CUSTOMER", orToday(asOf));
    }

    @GetMapping("/payables")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<PartyRow> payables(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return service.partyBalances(JwtClaims.companyId(jwt), "SUPPLIER", orToday(asOf));
    }

    @GetMapping("/day-book")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<DayBookRow> dayBook(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate f = from != null ? from : LocalDate.now().withDayOfMonth(1);
        return service.dayBook(JwtClaims.companyId(jwt), f, orToday(to));
    }

    @GetMapping("/gst-summary")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public GstSummary gstSummary(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate f = from != null ? from : LocalDate.now().withDayOfMonth(1);
        return service.gstSummary(JwtClaims.companyId(jwt), f, orToday(to));
    }

    @GetMapping("/branch-pnl")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<BranchPnlRow> branchPnl(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate f = from != null ? from : LocalDate.now().withDayOfMonth(1);
        return service.branchProfitability(JwtClaims.companyId(jwt), f, orToday(to));
    }
}
