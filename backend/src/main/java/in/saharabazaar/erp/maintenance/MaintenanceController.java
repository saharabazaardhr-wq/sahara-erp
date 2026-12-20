package in.saharabazaar.erp.maintenance;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.maintenance.dto.MaintenanceDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Maintenance, equipment & incidents API (Blueprint §4.16). */
@RestController
@RequestMapping("/api/v1")
public class MaintenanceController {

    private final MaintenanceService service;

    public MaintenanceController(MaintenanceService service) {
        this.service = service;
    }

    // Equipment
    @GetMapping("/equipment")
    @PreAuthorize("hasAuthority('SCOPE_maintenance.read')")
    public PageResponse<EquipmentResponse> listEquipment(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listEquipment(JwtClaims.companyId(jwt),
                PageRequest.of(page, size, Sort.by("code"))), EquipmentResponse::from);
    }

    @PostMapping("/equipment")
    @PreAuthorize("hasAuthority('SCOPE_maintenance.write')")
    public EquipmentResponse createEquipment(@AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody CreateEquipmentRequest req) {
        return EquipmentResponse.from(service.createEquipment(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req));
    }

    // Breakdown tickets
    @GetMapping("/breakdown-tickets")
    @PreAuthorize("hasAuthority('SCOPE_maintenance.read')")
    public PageResponse<BreakdownResponse> listTickets(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listTickets(JwtClaims.companyId(jwt),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "reportedAt"))), BreakdownResponse::from);
    }

    @PostMapping("/breakdown-tickets")
    @PreAuthorize("hasAuthority('SCOPE_maintenance.write')")
    public BreakdownResponse raiseTicket(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody CreateBreakdownRequest req) {
        return BreakdownResponse.from(service.raiseTicket(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req));
    }

    @PostMapping("/breakdown-tickets/{id}/resolve")
    @PreAuthorize("hasAuthority('SCOPE_maintenance.write')")
    public BreakdownResponse resolveTicket(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return BreakdownResponse.from(service.resolveTicket(JwtClaims.companyId(jwt), id));
    }

    // Incidents
    @GetMapping("/incidents")
    @PreAuthorize("hasAuthority('SCOPE_maintenance.read')")
    public PageResponse<IncidentResponse> listIncidents(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listIncidents(JwtClaims.companyId(jwt),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))), IncidentResponse::from);
    }

    @PostMapping("/incidents")
    @PreAuthorize("hasAuthority('SCOPE_maintenance.write')")
    public IncidentResponse logIncident(@AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody CreateIncidentRequest req) {
        return IncidentResponse.from(service.logIncident(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req));
    }
}
