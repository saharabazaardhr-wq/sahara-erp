package in.saharabazaar.erp.recruitment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class RecruitmentDtos {
    private RecruitmentDtos() {}

    // ---- Requisition (#03a) ----
    public record CreateRequisitionRequest(
            @NotBlank String designation, String department, Integer headcount,
            String justification, UUID storeId) {}

    public record RequisitionResponse(UUID id, String department, String designation,
                                      Integer headcount, String status, Integer version) {
        public static RequisitionResponse from(JobRequisition r) {
            return new RequisitionResponse(r.getId(), r.getDepartment(), r.getDesignation(),
                    r.getHeadcount(), r.getStatus(), r.getVersion());
        }
    }

    // ---- Candidate (#03b) ----
    public record CreateCandidateRequest(
            @NotBlank String fullName, String phone, String email,
            String appliedDesignation, String source, UUID requisitionId) {}

    public record UpdateCandidateStatusRequest(@NotBlank String status, String interviewNotes) {}

    public record CandidateResponse(UUID id, String fullName, String phone, String email,
                                    String appliedDesignation, String source, String status, Integer version) {
        public static CandidateResponse from(Candidate c) {
            return new CandidateResponse(c.getId(), c.getFullName(), c.getPhone(), c.getEmail(),
                    c.getAppliedDesignation(), c.getSource(), c.getStatus(), c.getVersion());
        }
    }

    // ---- Offer (#03c) ----
    public record CreateOfferRequest(
            @NotNull UUID candidateId, String designation, BigDecimal offeredCtc, LocalDate joinDate) {}

    public record OfferResponse(UUID id, UUID candidateId, String designation, BigDecimal offeredCtc,
                                LocalDate joinDate, String status, Integer version) {
        public static OfferResponse from(JobOffer o) {
            return new OfferResponse(o.getId(), o.getCandidateId(), o.getDesignation(), o.getOfferedCtc(),
                    o.getJoinDate(), o.getStatus(), o.getVersion());
        }
    }

    // ---- Joining (#04) ----
    public record CreateJoiningRequest(UUID candidateId, UUID employeeId, LocalDate joinDate) {}

    public record UpdateChecklistRequest(
            Boolean docsVerified, Boolean idCardIssued, Boolean deviceMapped,
            Boolean departmentAllocated, Boolean trainingAssigned, String status) {}

    public record JoiningResponse(UUID id, UUID candidateId, UUID employeeId, LocalDate joinDate, String status,
                                  boolean docsVerified, boolean idCardIssued, boolean deviceMapped,
                                  boolean departmentAllocated, boolean trainingAssigned, Integer version) {
        public static JoiningResponse from(Joining j) {
            return new JoiningResponse(j.getId(), j.getCandidateId(), j.getEmployeeId(), j.getJoinDate(), j.getStatus(),
                    j.isDocsVerified(), j.isIdCardIssued(), j.isDeviceMapped(),
                    j.isDepartmentAllocated(), j.isTrainingAssigned(), j.getVersion());
        }
    }
}
