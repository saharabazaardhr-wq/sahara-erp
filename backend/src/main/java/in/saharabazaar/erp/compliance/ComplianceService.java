package in.saharabazaar.erp.compliance;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.compliance.ComplianceDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

/** Disciplinary, grievance, POSH, legal compliance (Blueprint #16–18, #25–26). */
@Service
public class ComplianceService {

    private final DisciplinaryCaseRepository disciplinary;
    private final GrievanceRepository grievances;
    private final PoshCaseRepository posh;
    private final ComplianceObligationRepository obligations;

    public ComplianceService(DisciplinaryCaseRepository disciplinary, GrievanceRepository grievances,
                             PoshCaseRepository posh, ComplianceObligationRepository obligations) {
        this.disciplinary = disciplinary;
        this.grievances = grievances;
        this.posh = posh;
        this.obligations = obligations;
    }

    // ---- Disciplinary ----
    @Transactional(readOnly = true)
    public Page<DisciplinaryCase> listDisciplinary(UUID companyId, Pageable p) { return disciplinary.findByCompanyId(companyId, p); }

    @Transactional
    public DisciplinaryCase createDisciplinary(UUID companyId, CreateDisciplinaryRequest req) {
        DisciplinaryCase d = new DisciplinaryCase();
        d.setCompanyId(companyId);
        d.setEmployeeId(req.employeeId());
        d.setIncidentType(req.incidentType());
        d.setDescription(req.description());
        d.setActionTaken(req.actionTaken());
        d.setOpenedAt(req.openedAt() != null ? req.openedAt() : LocalDate.now());
        d.setStatus("OPEN");
        return disciplinary.save(d);
    }

    @Transactional
    public DisciplinaryCase setDisciplinaryStatus(UUID companyId, UUID id, String status) {
        DisciplinaryCase d = disciplinary.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Case not found: " + id));
        d.setStatus(status);
        if ("CLOSED".equals(status)) d.setClosedAt(LocalDate.now());
        return disciplinary.save(d);
    }

    // ---- Grievance ----
    @Transactional(readOnly = true)
    public Page<Grievance> listGrievances(UUID companyId, Pageable p) { return grievances.findByCompanyId(companyId, p); }

    @Transactional
    public Grievance createGrievance(UUID companyId, CreateGrievanceRequest req) {
        Grievance g = new Grievance();
        g.setCompanyId(companyId);
        g.setEmployeeId(req.employeeId());
        g.setCategory(req.category());
        g.setDescription(req.description());
        g.setConfidential(Boolean.TRUE.equals(req.confidential()));
        g.setStatus("OPEN");
        return grievances.save(g);
    }

    @Transactional
    public Grievance resolveGrievance(UUID companyId, UUID id, ResolveGrievanceRequest req) {
        Grievance g = grievances.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Grievance not found: " + id));
        g.setStatus(req.status());
        if (req.resolution() != null) g.setResolution(req.resolution());
        return grievances.save(g);
    }

    // ---- POSH ----
    @Transactional(readOnly = true)
    public Page<PoshCase> listPosh(UUID companyId, Pageable p) { return posh.findByCompanyId(companyId, p); }

    @Transactional
    public PoshCase createPosh(UUID companyId, CreatePoshRequest req) {
        PoshCase c = new PoshCase();
        c.setCompanyId(companyId);
        c.setComplaintNo(req.complaintNo());
        c.setSummary(req.summary());
        c.setReportedAt(req.reportedAt() != null ? req.reportedAt() : LocalDate.now());
        c.setStatus("REGISTERED");
        return posh.save(c);
    }

    @Transactional
    public PoshCase setPoshStatus(UUID companyId, UUID id, String status) {
        PoshCase c = posh.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("POSH case not found: " + id));
        c.setStatus(status);
        return posh.save(c);
    }

    // ---- Compliance obligations ----
    @Transactional(readOnly = true)
    public Page<ComplianceObligation> listObligations(UUID companyId, Pageable p) { return obligations.findByCompanyId(companyId, p); }

    @Transactional
    public ComplianceObligation createObligation(UUID companyId, CreateObligationRequest req) {
        ComplianceObligation o = new ComplianceObligation();
        o.setCompanyId(companyId);
        o.setLawName(req.lawName());
        o.setActivity(req.activity());
        o.setFrequency(req.frequency());
        o.setDueDate(req.dueDate());
        o.setResponsible(req.responsible());
        o.setStatus("AMBER");
        return obligations.save(o);
    }

    @Transactional
    public ComplianceObligation setObligationStatus(UUID companyId, UUID id, String status) {
        ComplianceObligation o = obligations.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Obligation not found: " + id));
        o.setStatus(status);
        return obligations.save(o);
    }
}
