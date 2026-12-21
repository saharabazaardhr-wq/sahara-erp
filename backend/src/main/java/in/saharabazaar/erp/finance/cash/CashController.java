package in.saharabazaar.erp.finance.cash;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.finance.cash.CashDtos.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Finance F2 · Module 8 — Cash Management API. */
@RestController
@RequestMapping("/api/v1/finance/cash")
public class CashController {

    private final CashService service;

    public CashController(CashService service) {
        this.service = service;
    }

    // ---- Cash books ----
    @GetMapping("/books")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<CashBookResponse> books(@AuthenticationPrincipal Jwt jwt) {
        return service.listCashBooks(JwtClaims.companyId(jwt));
    }

    @PostMapping("/books")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public CashBookResponse createBook(@AuthenticationPrincipal Jwt jwt,
                                       @Valid @RequestBody CreateCashBookRequest req) {
        CashBook b = service.createCashBook(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return CashBookResponse.of(b, java.math.BigDecimal.ZERO);
    }

    // ---- Movements ----
    @PostMapping("/movements")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public CashTxnResponse move(@AuthenticationPrincipal Jwt jwt,
                                @Valid @RequestBody CashMovementRequest req) {
        return CashTxnResponse.of(
                service.recordMovement(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req));
    }

    // ---- Daily cash book ----
    @GetMapping("/day")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public CashDayResponse day(@AuthenticationPrincipal Jwt jwt,
                               @RequestParam UUID cashBookId,
                               @RequestParam(required = false) String date) {
        LocalDate d = date != null ? LocalDate.parse(date) : LocalDate.now();
        return service.getDay(JwtClaims.companyId(jwt), cashBookId, d);
    }

    @PostMapping("/day/lock")
    @PreAuthorize("hasAuthority('SCOPE_finance.post')")
    public CashDayResponse lock(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LockDayRequest req) {
        service.lockDay(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return service.getDay(JwtClaims.companyId(jwt), req.cashBookId(), req.bookDate());
    }

    @PostMapping("/day/reopen")
    @PreAuthorize("hasAuthority('SCOPE_finance.post')")
    public CashDayResponse reopen(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LockDayRequest req) {
        service.reopenDay(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return service.getDay(JwtClaims.companyId(jwt), req.cashBookId(), req.bookDate());
    }

    // ---- Till sessions ----
    @PostMapping("/till/open")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public TillSessionResponse openTill(@AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody OpenTillRequest req) {
        TillSession s = service.openTill(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return service.getTill(JwtClaims.companyId(jwt), s.getId());
    }

    @PostMapping("/till/{id}/close")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public TillSessionResponse closeTill(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                         @Valid @RequestBody CloseTillRequest req) {
        service.closeTill(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), id, req);
        return service.getTill(JwtClaims.companyId(jwt), id);
    }

    @PostMapping("/till/{id}/approve")
    @PreAuthorize("hasAuthority('SCOPE_finance.post')")
    public TillSessionResponse approveTill(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                           @Valid @RequestBody ApproveTillRequest req) {
        service.approveTill(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), id, req);
        return service.getTill(JwtClaims.companyId(jwt), id);
    }

    @GetMapping("/till/{id}")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public TillSessionResponse till(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.getTill(JwtClaims.companyId(jwt), id);
    }

    @GetMapping("/tills")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<TillSessionResponse> tills(@AuthenticationPrincipal Jwt jwt,
                                           @RequestParam(required = false) UUID branchId) {
        UUID companyId = JwtClaims.companyId(jwt);
        return service.listTills(companyId, branchId).stream()
                .map(s -> service.getTill(companyId, s.getId())).toList();
    }
}
