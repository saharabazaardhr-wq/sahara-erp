package in.saharabazaar.erp.payroll;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.payroll.PayrollDtos.CreateAdvanceRequest;
import in.saharabazaar.erp.payroll.PayrollDtos.CreateReimbursementRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/** Advances / loans + reimbursements (Blueprint §11–12). */
@Service
public class BenefitsService {

    private final StaffAdvanceRepository advances;
    private final ReimbursementRepository reimbursements;

    public BenefitsService(StaffAdvanceRepository advances, ReimbursementRepository reimbursements) {
        this.advances = advances;
        this.reimbursements = reimbursements;
    }

    // ---- Advances ----
    @Transactional(readOnly = true)
    public Page<StaffAdvance> listAdvances(UUID companyId, Pageable p) {
        return advances.findByCompanyId(companyId, p);
    }

    @Transactional
    public StaffAdvance createAdvance(UUID companyId, CreateAdvanceRequest req) {
        StaffAdvance a = new StaffAdvance();
        a.setCompanyId(companyId);
        a.setEmployeeId(req.employeeId());
        a.setAdvanceType(req.advanceType() != null ? req.advanceType() : "ADVANCE");
        a.setAmount(req.amount());
        a.setInstallments(req.installments() != null ? req.installments() : 1);
        a.setReason(req.reason());
        a.setStatus("REQUESTED");
        return advances.save(a);
    }

    @Transactional
    public StaffAdvance decideAdvance(UUID companyId, UUID id, UUID actorId, String status) {
        StaffAdvance a = advances.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Advance not found: " + id));
        a.setStatus(status);
        a.setApprovedBy(actorId);
        return advances.save(a);
    }

    @Transactional
    public StaffAdvance recover(UUID companyId, UUID id, BigDecimal amount) {
        StaffAdvance a = advances.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Advance not found: " + id));
        a.setRecoveredAmount(a.getRecoveredAmount().add(amount));
        if (a.getRecoveredAmount().compareTo(a.getAmount()) >= 0) {
            a.setStatus("CLOSED");
        }
        return advances.save(a);
    }

    // ---- Reimbursements ----
    @Transactional(readOnly = true)
    public Page<Reimbursement> listReimbursements(UUID companyId, Pageable p) {
        return reimbursements.findByCompanyId(companyId, p);
    }

    @Transactional
    public Reimbursement createReimbursement(UUID companyId, CreateReimbursementRequest req) {
        Reimbursement r = new Reimbursement();
        r.setCompanyId(companyId);
        r.setEmployeeId(req.employeeId());
        r.setExpenseType(req.expenseType());
        r.setAmount(req.amount());
        r.setDescription(req.description());
        r.setStatus("REQUESTED");
        return reimbursements.save(r);
    }

    @Transactional
    public Reimbursement decideReimbursement(UUID companyId, UUID id, UUID actorId, String status) {
        Reimbursement r = reimbursements.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Reimbursement not found: " + id));
        r.setStatus(status);
        r.setApprovedBy(actorId);
        return reimbursements.save(r);
    }
}
