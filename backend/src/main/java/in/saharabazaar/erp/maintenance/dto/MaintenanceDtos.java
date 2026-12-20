package in.saharabazaar.erp.maintenance.dto;

import in.saharabazaar.erp.maintenance.BreakdownTicket;
import in.saharabazaar.erp.maintenance.Equipment;
import in.saharabazaar.erp.maintenance.Incident;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public final class MaintenanceDtos {
    private MaintenanceDtos() {}

    // ---- Equipment ----
    public record CreateEquipmentRequest(
            @NotBlank String code, @NotBlank String name, @NotBlank String equipType,
            UUID storeId, UUID locationId, String serialNo) {}

    public record EquipmentResponse(UUID id, String code, String name, String equipType,
                                    String status, Integer version) {
        public static EquipmentResponse from(Equipment e) {
            return new EquipmentResponse(e.getId(), e.getCode(), e.getName(), e.getEquipType(),
                    e.getStatus(), e.getVersion());
        }
    }

    // ---- Breakdown tickets ----
    public record CreateBreakdownRequest(
            @NotNull UUID equipmentId, @NotBlank String issue, String severity, String vendor) {}

    public record BreakdownResponse(UUID id, String ticketNo, UUID equipmentId, String issue,
                                    String severity, String status) {
        public static BreakdownResponse from(BreakdownTicket t) {
            return new BreakdownResponse(t.getId(), t.getTicketNo(), t.getEquipmentId(), t.getIssue(),
                    t.getSeverity(), t.getStatus());
        }
    }

    // ---- Incidents ----
    public record CreateIncidentRequest(
            @NotBlank String incidentType, String severity, UUID storeId, String description) {}

    public record IncidentResponse(UUID id, String incidentNo, String incidentType, String severity,
                                   String status) {
        public static IncidentResponse from(Incident i) {
            return new IncidentResponse(i.getId(), i.getIncidentNo(), i.getIncidentType(),
                    i.getSeverity(), i.getStatus());
        }
    }
}
