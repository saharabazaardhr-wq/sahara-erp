package in.saharabazaar.erp.store;

import in.saharabazaar.erp.common.JwtClaims;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Branches (stores) — Multi-Branch accounting (F1 #6). */
@RestController
@RequestMapping("/api/v1/stores")
public class StoreController {

    private final StoreRepository stores;

    public StoreController(StoreRepository stores) { this.stores = stores; }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<Store> list(@AuthenticationPrincipal Jwt jwt) {
        return stores.findByCompanyIdOrderByCode(JwtClaims.companyId(jwt));
    }

    public record StoreReq(String code, String name, String gstin, String phone, Boolean warehouse) {}
    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public Store create(@AuthenticationPrincipal Jwt jwt, @RequestBody StoreReq r) {
        Store s = new Store();
        s.setId(UUID.randomUUID());
        s.setCompanyId(JwtClaims.companyId(jwt));
        s.setCode(r.code());
        s.setName(r.name());
        s.setGstin(r.gstin());
        s.setPhone(r.phone());
        s.setWarehouse(Boolean.TRUE.equals(r.warehouse()));
        return stores.save(s);
    }
}
