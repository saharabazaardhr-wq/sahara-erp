package in.saharabazaar.erp.lifecycle;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.lifecycle.LifecycleDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Contractor, promotion/transfer, exit & F&F, assets, welfare (Blueprint #20,22,23,24,27,28). */
@Service
public class LifecycleService {

    private final ContractorRepository contractors;
    private final PromotionTransferRepository pts;
    private final ExitRecordRepository exits;
    private final AssetRepository assets;
    private final WelfareRepository welfare;

    public LifecycleService(ContractorRepository contractors, PromotionTransferRepository pts,
                            ExitRecordRepository exits, AssetRepository assets, WelfareRepository welfare) {
        this.contractors = contractors;
        this.pts = pts;
        this.exits = exits;
        this.assets = assets;
        this.welfare = welfare;
    }

    private static BigDecimal nz(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }

    // ---- Contractor ----
    @Transactional(readOnly = true)
    public Page<Contractor> listContractors(UUID companyId, Pageable p) { return contractors.findByCompanyId(companyId, p); }

    @Transactional
    public Contractor createContractor(UUID companyId, CreateContractorRequest req) {
        Contractor c = new Contractor();
        c.setCompanyId(companyId);
        c.setAgencyName(req.agencyName());
        c.setServiceType(req.serviceType());
        c.setContact(req.contact());
        c.setLicenseNo(req.licenseNo());
        c.setPfCompliant(Boolean.TRUE.equals(req.pfCompliant()));
        c.setEsiCompliant(Boolean.TRUE.equals(req.esiCompliant()));
        c.setContractEnd(req.contractEnd());
        c.setStatus("ACTIVE");
        return contractors.save(c);
    }

    @Transactional
    public Contractor setContractorStatus(UUID companyId, UUID id, String status) {
        Contractor c = contractors.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Contractor not found: " + id));
        c.setStatus(status);
        return contractors.save(c);
    }

    // ---- Promotion / transfer ----
    @Transactional(readOnly = true)
    public Page<PromotionTransfer> listPts(UUID companyId, Pageable p) { return pts.findByCompanyId(companyId, p); }

    @Transactional
    public PromotionTransfer createPt(UUID companyId, CreatePtRequest req) {
        PromotionTransfer pt = new PromotionTransfer();
        pt.setCompanyId(companyId);
        pt.setEmployeeId(req.employeeId());
        pt.setChangeType(req.changeType());
        pt.setFromValue(req.fromValue());
        pt.setToValue(req.toValue());
        pt.setEffectiveDate(req.effectiveDate());
        pt.setStatus("PENDING");
        return pts.save(pt);
    }

    @Transactional
    public PromotionTransfer setPtStatus(UUID companyId, UUID id, String status) {
        PromotionTransfer pt = pts.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Record not found: " + id));
        pt.setStatus(status);
        return pts.save(pt);
    }

    // ---- Exit & F&F ----
    @Transactional(readOnly = true)
    public Page<ExitRecord> listExits(UUID companyId, Pageable p) { return exits.findByCompanyId(companyId, p); }

    @Transactional
    public ExitRecord createExit(UUID companyId, CreateExitRequest req) {
        ExitRecord e = new ExitRecord();
        e.setCompanyId(companyId);
        e.setEmployeeId(req.employeeId());
        e.setResignationDate(req.resignationDate());
        e.setLastWorkingDay(req.lastWorkingDay());
        e.setReason(req.reason());
        e.setNoticeDays(req.noticeDays());
        e.setStatus("INITIATED");
        return exits.save(e);
    }

    @Transactional
    public ExitRecord settleExit(UUID companyId, UUID id, SettleRequest req) {
        ExitRecord e = exits.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Exit not found: " + id));
        e.setLeaveEncashment(nz(req.leaveEncashment()));
        e.setGratuity(nz(req.gratuity()));
        e.setOtherDues(nz(req.otherDues()));
        e.setDeductions(nz(req.deductions()));
        BigDecimal net = e.getLeaveEncashment().add(e.getGratuity()).add(e.getOtherDues()).subtract(e.getDeductions());
        e.setNetSettlement(net);
        e.setStatus("SETTLED");
        return exits.save(e);
    }

    @Transactional
    public ExitRecord setExitStatus(UUID companyId, UUID id, String status) {
        ExitRecord e = exits.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Exit not found: " + id));
        e.setStatus(status);
        return exits.save(e);
    }

    // ---- Assets ----
    @Transactional(readOnly = true)
    public Page<Asset> listAssets(UUID companyId, Pageable p) { return assets.findByCompanyId(companyId, p); }

    @Transactional
    public Asset createAsset(UUID companyId, CreateAssetRequest req) {
        Asset a = new Asset();
        a.setCompanyId(companyId);
        a.setAssetType(req.assetType());
        a.setCode(req.code());
        a.setAssignedTo(req.assignedTo());
        a.setIssueDate(req.issueDate() != null ? req.issueDate() : LocalDate.now());
        a.setStatus("ISSUED");
        return assets.save(a);
    }

    @Transactional
    public Asset returnAsset(UUID companyId, UUID id) {
        Asset a = assets.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Asset not found: " + id));
        a.setStatus("RETURNED");
        a.setReturnDate(LocalDate.now());
        return assets.save(a);
    }

    // ---- Welfare ----
    @Transactional(readOnly = true)
    public Page<Welfare> listWelfare(UUID companyId, Pageable p) { return welfare.findByCompanyId(companyId, p); }

    @Transactional
    public Welfare createWelfare(UUID companyId, CreateWelfareRequest req) {
        Welfare w = new Welfare();
        w.setCompanyId(companyId);
        w.setEmployeeId(req.employeeId());
        w.setBenefitType(req.benefitType());
        w.setDescription(req.description());
        w.setBenefitDate(req.benefitDate() != null ? req.benefitDate() : LocalDate.now());
        return welfare.save(w);
    }
}
