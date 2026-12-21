package in.saharabazaar.erp.finance;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.finance.dto.FinanceDtos.CreateJournalRequest;
import in.saharabazaar.erp.finance.dto.FinanceDtos.JournalResponse;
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

/** Journals / general ledger API (Blueprint §4.14). */
@RestController
@RequestMapping("/api/v1/journals")
public class JournalController {

    private final JournalService service;

    public JournalController(JournalService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public PageResponse<JournalResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Journal> result = service.list(JwtClaims.companyId(jwt),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "postingDate")));
        return PageResponse.of(result, JournalResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public JournalResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return JournalResponse.from(service.get(JwtClaims.companyId(jwt), id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public ResponseEntity<JournalResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateJournalRequest request) {
        Journal created = service.create(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/journals/" + created.getId()))
                .body(JournalResponse.from(created));
    }

    /** Post (maker-checker): enforces debit = credit and open period via the DB (§4.14). */
    @PostMapping("/{id}/post")
    @PreAuthorize("hasAuthority('SCOPE_finance.post')")
    public JournalResponse post(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return JournalResponse.from(service.post(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }

    @PostMapping("/{id}/reverse")
    @PreAuthorize("hasAuthority('SCOPE_finance.post')")
    public JournalResponse reverse(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return JournalResponse.from(service.reverse(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }
}
