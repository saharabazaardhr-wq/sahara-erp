package in.saharabazaar.erp.hr.dto;

import in.saharabazaar.erp.hr.Attendance;
import in.saharabazaar.erp.hr.Employee;
import in.saharabazaar.erp.hr.EmployeeDocument;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class HrDtos {
    private HrDtos() {}

    /** Create employee — full digital file (Blueprint §3). Only code & name are mandatory. */
    public record CreateEmployeeRequest(
            @NotBlank String empCode,
            @NotBlank String fullName,
            UUID appUserId,
            UUID storeId,
            UUID departmentId,
            String designation,
            LocalDate dateOfJoining,
            String phone,
            // personal
            String fatherHusbandName,
            LocalDate dateOfBirth,
            String gender,
            String email,
            String currentAddress,
            String permanentAddress,
            // employment
            String employmentType,
            Integer probationMonths,
            String gradeBand,
            Integer noticePeriodDays,
            String weeklyOff,
            // bank & statutory
            String bankAccountNo,
            String bankIfsc,
            String bankName,
            String pan,
            String uan,
            String esicIpNo,
            Boolean pfApplicable,
            Boolean esiApplicable,
            String nomineeName,
            String nomineeRelation
    ) {}

    /** Compact row for lists. */
    public record EmployeeResponse(UUID id, String empCode, String fullName, String designation,
                                   String employmentType, UUID storeId, String employmentStatus,
                                   String phone, Integer version) {
        public static EmployeeResponse from(Employee e) {
            return new EmployeeResponse(e.getId(), e.getEmpCode(), e.getFullName(), e.getDesignation(),
                    e.getEmploymentType(), e.getStoreId(), e.getEmploymentStatus(), e.getPhone(), e.getVersion());
        }
    }

    /** Full digital file for the detail view. */
    public record EmployeeDetailResponse(
            UUID id, String empCode, String fullName, String fatherHusbandName, LocalDate dateOfBirth,
            String gender, String phone, String email, String currentAddress, String permanentAddress,
            String idVerificationStatus, UUID storeId, UUID departmentId, String designation,
            String employmentType, LocalDate dateOfJoining, Integer probationMonths, LocalDate confirmationDate,
            String gradeBand, Integer noticePeriodDays, String weeklyOff, String employmentStatus,
            String bankAccountNo, String bankIfsc, String bankName, String pan, String uan, String esicIpNo,
            boolean pfApplicable, boolean esiApplicable, String nomineeName, String nomineeRelation,
            Integer version) {
        public static EmployeeDetailResponse from(Employee e) {
            return new EmployeeDetailResponse(
                    e.getId(), e.getEmpCode(), e.getFullName(), e.getFatherHusbandName(), e.getDateOfBirth(),
                    e.getGender(), e.getPhone(), e.getEmail(), e.getCurrentAddress(), e.getPermanentAddress(),
                    e.getIdVerificationStatus(), e.getStoreId(), e.getDepartmentId(), e.getDesignation(),
                    e.getEmploymentType(), e.getDateOfJoining(), e.getProbationMonths(), e.getConfirmationDate(),
                    e.getGradeBand(), e.getNoticePeriodDays(), e.getWeeklyOff(), e.getEmploymentStatus(),
                    e.getBankAccountNo(), e.getBankIfsc(), e.getBankName(), e.getPan(), e.getUan(), e.getEsicIpNo(),
                    e.isPfApplicable(), e.isEsiApplicable(), e.getNomineeName(), e.getNomineeRelation(),
                    e.getVersion());
        }
    }

    /** Add a document to the employee's digital file (Blueprint §3.D/§19). */
    public record CreateDocumentRequest(
            @NotBlank String docType,
            String docNumber,
            String fileUrl,
            LocalDate issueDate,
            LocalDate expiryDate
    ) {}

    public record DocumentResponse(UUID id, UUID employeeId, String docType, String docNumber,
                                   String fileUrl, LocalDate issueDate, LocalDate expiryDate,
                                   String verificationStatus, Instant uploadedAt) {
        public static DocumentResponse from(EmployeeDocument d) {
            return new DocumentResponse(d.getId(), d.getEmployeeId(), d.getDocType(), d.getDocNumber(),
                    d.getFileUrl(), d.getIssueDate(), d.getExpiryDate(), d.getVerificationStatus(), d.getUploadedAt());
        }
    }

    public record AttendanceRequest(@NotNull UUID employeeId, LocalDate businessDate, String source) {}

    public record AttendanceResponse(UUID id, UUID employeeId, LocalDate businessDate,
                                     Instant checkIn, Instant checkOut, String status) {
        public static AttendanceResponse from(Attendance a) {
            return new AttendanceResponse(a.getId(), a.getEmployeeId(), a.getBusinessDate(),
                    a.getCheckIn(), a.getCheckOut(), a.getStatus());
        }
    }
}
