package in.saharabazaar.erp.crm;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.crm.dto.CustomerDtos.LoyaltyBalanceResponse;
import in.saharabazaar.erp.crm.dto.CustomerDtos.LoyaltyPostRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Loyalty API under a customer (Blueprint §4.10). */
@RestController
@RequestMapping("/api/v1/customers/{customerId}/loyalty")
public class LoyaltyController {

    private final LoyaltyService service;

    public LoyaltyController(LoyaltyService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_crm.read')")
    public LoyaltyBalanceResponse balance(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID customerId) {
        LoyaltyAccount a = service.balance(JwtClaims.companyId(jwt), customerId);
        return new LoyaltyBalanceResponse(customerId, a.getId(), a.getPointsBalance(), a.getTier());
    }

    @PostMapping("/earn")
    @PreAuthorize("hasAuthority('SCOPE_crm.write')")
    public LoyaltyBalanceResponse earn(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID customerId,
                                       @Valid @RequestBody LoyaltyPostRequest req) {
        LoyaltyAccount a = service.earn(JwtClaims.companyId(jwt), customerId, req.points(),
                req.sourceType(), req.sourceId(), req.reason(), JwtClaims.actorId(jwt));
        return new LoyaltyBalanceResponse(customerId, a.getId(), a.getPointsBalance(), a.getTier());
    }

    @PostMapping("/redeem")
    @PreAuthorize("hasAuthority('SCOPE_crm.write')")
    public LoyaltyBalanceResponse redeem(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID customerId,
                                         @Valid @RequestBody LoyaltyPostRequest req) {
        LoyaltyAccount a = service.redeem(JwtClaims.companyId(jwt), customerId, req.points(),
                req.sourceType(), req.sourceId(), req.reason(), JwtClaims.actorId(jwt));
        return new LoyaltyBalanceResponse(customerId, a.getId(), a.getPointsBalance(), a.getTier());
    }
}
