package in.saharabazaar.erp.inventory;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.inventory.dto.AvailabilityResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Inventory API (Blueprint §4.6, §9). */
@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    /** Available-to-sell for a product, optionally scoped to a store. */
    @GetMapping("/availability")
    @PreAuthorize("hasAuthority('SCOPE_inventory.read')")
    public AvailabilityResponse availability(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam UUID productId,
            @RequestParam(required = false) UUID storeId) {
        return service.availability(JwtClaims.companyId(jwt), productId, storeId);
    }
}
