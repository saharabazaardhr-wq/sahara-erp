package in.saharabazaar.erp.maintenance;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.maintenance.dto.MaintenanceDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class MaintenanceService {

    private final EquipmentRepository equipment;
    private final BreakdownTicketRepository tickets;
    private final IncidentRepository incidents;

    public MaintenanceService(EquipmentRepository equipment, BreakdownTicketRepository tickets,
                              IncidentRepository incidents) {
        this.equipment = equipment;
        this.tickets = tickets;
        this.incidents = incidents;
    }

    // ---- Equipment ----
    @Transactional(readOnly = true)
    public Page<Equipment> listEquipment(UUID companyId, Pageable p) { return equipment.findByCompanyId(companyId, p); }

    @Transactional
    public Equipment createEquipment(UUID companyId, UUID actorId, CreateEquipmentRequest req) {
        if (equipment.existsByCompanyIdAndCode(companyId, req.code())) {
            throw new IllegalArgumentException("Equipment code already exists: " + req.code());
        }
        Equipment e = new Equipment();
        e.setCompanyId(companyId);
        e.setCode(req.code());
        e.setName(req.name());
        e.setEquipType(req.equipType());
        e.setStoreId(req.storeId());
        e.setLocationId(req.locationId());
        e.setSerialNo(req.serialNo());
        e.setStatus("OPERATIONAL");
        e.setCreatedBy(actorId);
        e.setUpdatedBy(actorId);
        return equipment.save(e);
    }

    // ---- Breakdown tickets ----
    @Transactional(readOnly = true)
    public Page<BreakdownTicket> listTickets(UUID companyId, Pageable p) { return tickets.findByCompanyId(companyId, p); }

    @Transactional
    public BreakdownTicket raiseTicket(UUID companyId, UUID actorId, CreateBreakdownRequest req) {
        BreakdownTicket t = new BreakdownTicket();
        t.setCompanyId(companyId);
        t.setEquipmentId(req.equipmentId());
        t.setTicketNo(tickets.nextTicketNo(companyId));
        t.setIssue(req.issue());
        t.setSeverity(req.severity());
        t.setVendor(req.vendor());
        t.setReportedBy(actorId);
        t.setStatus("OPEN");
        // flag the equipment as in breakdown
        equipment.findByIdAndCompanyId(req.equipmentId(), companyId).ifPresent(e -> {
            e.setStatus("BREAKDOWN");
            equipment.save(e);
        });
        return tickets.save(t);
    }

    @Transactional
    public BreakdownTicket resolveTicket(UUID companyId, UUID id) {
        BreakdownTicket t = tickets.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Ticket not found: " + id));
        t.setStatus("RESOLVED");
        t.setResolvedAt(Instant.now());
        equipment.findByIdAndCompanyId(t.getEquipmentId(), companyId).ifPresent(e -> {
            e.setStatus("OPERATIONAL");
            equipment.save(e);
        });
        return tickets.save(t);
    }

    // ---- Incidents ----
    @Transactional(readOnly = true)
    public Page<Incident> listIncidents(UUID companyId, Pageable p) { return incidents.findByCompanyId(companyId, p); }

    @Transactional
    public Incident logIncident(UUID companyId, UUID actorId, CreateIncidentRequest req) {
        Incident i = new Incident();
        i.setCompanyId(companyId);
        i.setIncidentNo(incidents.nextIncidentNo(companyId));
        i.setIncidentType(req.incidentType());
        i.setSeverity(req.severity());
        i.setStoreId(req.storeId());
        i.setDescription(req.description());
        i.setOwnerId(actorId);
        i.setCreatedBy(actorId);
        i.setStatus("OPEN");
        return incidents.save(i);
    }
}
