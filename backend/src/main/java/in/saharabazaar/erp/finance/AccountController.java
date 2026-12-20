package in.saharabazaar.erp.finance;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.finance.dto.FinanceDtos.AccountResponse;
import in.saharabazaar.erp.finance.dto.FinanceDtos.CreateAccountRequest;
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

/** Chart of accounts API (Blueprint §4.14). */
@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public PageResponse<AccountResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Page<Account> result = service.list(JwtClaims.companyId(jwt),
                PageRequest.of(page, size, Sort.by("code")));
        return PageResponse.of(result, AccountResponse::from);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public ResponseEntity<AccountResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateAccountRequest request) {
        Account created = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/accounts/" + created.getId()))
                .body(AccountResponse.from(created));
    }
}
