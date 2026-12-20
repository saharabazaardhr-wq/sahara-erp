package in.saharabazaar.erp.recruitment;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.recruitment.RecruitmentDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Recruitment pipeline + joining/onboarding (Blueprint §4 #03–#04). */
@Service
public class RecruitmentService {

    private final JobRequisitionRepository requisitions;
    private final CandidateRepository candidates;
    private final JobOfferRepository offers;
    private final JoiningRepository joinings;

    public RecruitmentService(JobRequisitionRepository requisitions, CandidateRepository candidates,
                              JobOfferRepository offers, JoiningRepository joinings) {
        this.requisitions = requisitions;
        this.candidates = candidates;
        this.offers = offers;
        this.joinings = joinings;
    }

    // ---- Requisitions ----
    @Transactional(readOnly = true)
    public Page<JobRequisition> listRequisitions(UUID companyId, Pageable p) {
        return requisitions.findByCompanyId(companyId, p);
    }

    @Transactional
    public JobRequisition createRequisition(UUID companyId, UUID actorId, CreateRequisitionRequest req) {
        JobRequisition r = new JobRequisition();
        r.setCompanyId(companyId);
        r.setDesignation(req.designation());
        r.setDepartment(req.department());
        r.setHeadcount(req.headcount() != null ? req.headcount() : 1);
        r.setJustification(req.justification());
        r.setStoreId(req.storeId());
        r.setStatus("REQUESTED");
        r.setCreatedBy(actorId);
        r.setUpdatedBy(actorId);
        return requisitions.save(r);
    }

    @Transactional
    public JobRequisition approveRequisition(UUID companyId, UUID id, UUID actorId) {
        JobRequisition r = requisitions.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Requisition not found: " + id));
        r.setStatus("APPROVED");
        r.setApprovedBy(actorId);
        r.setUpdatedBy(actorId);
        return requisitions.save(r);
    }

    // ---- Candidates ----
    @Transactional(readOnly = true)
    public Page<Candidate> listCandidates(UUID companyId, Pageable p) {
        return candidates.findByCompanyId(companyId, p);
    }

    @Transactional
    public Candidate createCandidate(UUID companyId, UUID actorId, CreateCandidateRequest req) {
        Candidate c = new Candidate();
        c.setCompanyId(companyId);
        c.setFullName(req.fullName());
        c.setPhone(req.phone());
        c.setEmail(req.email());
        c.setAppliedDesignation(req.appliedDesignation());
        c.setSource(req.source());
        c.setRequisitionId(req.requisitionId());
        c.setStatus("APPLIED");
        c.setCreatedBy(actorId);
        c.setUpdatedBy(actorId);
        return candidates.save(c);
    }

    @Transactional
    public Candidate updateCandidateStatus(UUID companyId, UUID id, UUID actorId, UpdateCandidateStatusRequest req) {
        Candidate c = candidates.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Candidate not found: " + id));
        c.setStatus(req.status());
        if (req.interviewNotes() != null) c.setInterviewNotes(req.interviewNotes());
        c.setUpdatedBy(actorId);
        return candidates.save(c);
    }

    // ---- Offers ----
    @Transactional(readOnly = true)
    public Page<JobOffer> listOffers(UUID companyId, Pageable p) {
        return offers.findByCompanyId(companyId, p);
    }

    @Transactional
    public JobOffer createOffer(UUID companyId, UUID actorId, CreateOfferRequest req) {
        candidates.findByIdAndCompanyId(req.candidateId(), companyId)
                .orElseThrow(() -> new NotFoundException("Candidate not found: " + req.candidateId()));
        JobOffer o = new JobOffer();
        o.setCompanyId(companyId);
        o.setCandidateId(req.candidateId());
        o.setDesignation(req.designation());
        o.setOfferedCtc(req.offeredCtc());
        o.setJoinDate(req.joinDate());
        o.setStatus("DRAFT");
        o.setCreatedBy(actorId);
        o.setUpdatedBy(actorId);
        return offers.save(o);
    }

    @Transactional
    public JobOffer updateOfferStatus(UUID companyId, UUID id, UUID actorId, String status) {
        JobOffer o = offers.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Offer not found: " + id));
        o.setStatus(status);
        o.setUpdatedBy(actorId);
        return offers.save(o);
    }

    // ---- Joining ----
    @Transactional(readOnly = true)
    public Page<Joining> listJoinings(UUID companyId, Pageable p) {
        return joinings.findByCompanyId(companyId, p);
    }

    @Transactional
    public Joining createJoining(UUID companyId, UUID actorId, CreateJoiningRequest req) {
        Joining j = new Joining();
        j.setCompanyId(companyId);
        j.setCandidateId(req.candidateId());
        j.setEmployeeId(req.employeeId());
        j.setJoinDate(req.joinDate());
        j.setStatus("IN_PROGRESS");
        j.setCreatedBy(actorId);
        j.setUpdatedBy(actorId);
        return joinings.save(j);
    }

    @Transactional
    public Joining updateChecklist(UUID companyId, UUID id, UUID actorId, UpdateChecklistRequest req) {
        Joining j = joinings.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Joining not found: " + id));
        if (req.docsVerified() != null) j.setDocsVerified(req.docsVerified());
        if (req.idCardIssued() != null) j.setIdCardIssued(req.idCardIssued());
        if (req.deviceMapped() != null) j.setDeviceMapped(req.deviceMapped());
        if (req.departmentAllocated() != null) j.setDepartmentAllocated(req.departmentAllocated());
        if (req.trainingAssigned() != null) j.setTrainingAssigned(req.trainingAssigned());
        if (req.status() != null) j.setStatus(req.status());
        j.setUpdatedBy(actorId);
        return joinings.save(j);
    }
}
