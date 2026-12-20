package in.saharabazaar.erp.hr;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.hr.dto.HrDtos.AttendanceRequest;
import in.saharabazaar.erp.hr.dto.HrDtos.CreateDocumentRequest;
import in.saharabazaar.erp.hr.dto.HrDtos.CreateEmployeeRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class HrService {

    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final EmployeeDocumentRepository documents;

    public HrService(EmployeeRepository employees, AttendanceRepository attendance,
                     EmployeeDocumentRepository documents) {
        this.employees = employees;
        this.attendance = attendance;
        this.documents = documents;
    }

    @Transactional(readOnly = true)
    public Page<Employee> listEmployees(UUID companyId, String q, Pageable pageable) {
        return employees.search(companyId, q, pageable);
    }

    @Transactional(readOnly = true)
    public Employee getEmployee(UUID companyId, UUID id) {
        return employees.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Employee not found: " + id));
    }

    @Transactional
    public Employee createEmployee(UUID companyId, UUID actorId, CreateEmployeeRequest req) {
        if (employees.existsByCompanyIdAndEmpCode(companyId, req.empCode())) {
            throw new IllegalArgumentException("Employee code already exists: " + req.empCode());
        }
        Employee e = new Employee();
        e.setCompanyId(companyId);
        e.setEmpCode(req.empCode());
        e.setFullName(req.fullName());
        e.setAppUserId(req.appUserId());
        e.setStoreId(req.storeId());
        e.setDepartmentId(req.departmentId());
        e.setDesignation(req.designation());
        e.setDateOfJoining(req.dateOfJoining());
        e.setPhone(req.phone());
        // personal
        e.setFatherHusbandName(req.fatherHusbandName());
        e.setDateOfBirth(req.dateOfBirth());
        e.setGender(req.gender());
        e.setEmail(req.email());
        e.setCurrentAddress(req.currentAddress());
        e.setPermanentAddress(req.permanentAddress());
        // employment
        e.setEmploymentType(req.employmentType());
        e.setProbationMonths(req.probationMonths());
        e.setGradeBand(req.gradeBand());
        e.setNoticePeriodDays(req.noticePeriodDays());
        e.setWeeklyOff(req.weeklyOff());
        // bank & statutory
        e.setBankAccountNo(req.bankAccountNo());
        e.setBankIfsc(req.bankIfsc());
        e.setBankName(req.bankName());
        e.setPan(req.pan());
        e.setUan(req.uan());
        e.setEsicIpNo(req.esicIpNo());
        e.setPfApplicable(Boolean.TRUE.equals(req.pfApplicable()));
        e.setEsiApplicable(Boolean.TRUE.equals(req.esiApplicable()));
        e.setNomineeName(req.nomineeName());
        e.setNomineeRelation(req.nomineeRelation());
        e.setEmploymentStatus("ACTIVE");
        e.setCreatedBy(actorId);
        e.setUpdatedBy(actorId);
        return employees.save(e);
    }

    // ---- Documents (digital employee file, §3.D/§19) ----

    @Transactional(readOnly = true)
    public List<EmployeeDocument> listDocuments(UUID companyId, UUID employeeId) {
        return documents.findByCompanyIdAndEmployeeIdOrderByUploadedAtDesc(companyId, employeeId);
    }

    @Transactional
    public EmployeeDocument addDocument(UUID companyId, UUID employeeId, CreateDocumentRequest req) {
        // ensures the employee exists & belongs to the company
        getEmployee(companyId, employeeId);
        EmployeeDocument d = new EmployeeDocument();
        d.setCompanyId(companyId);
        d.setEmployeeId(employeeId);
        d.setDocType(req.docType());
        d.setDocNumber(req.docNumber());
        d.setFileUrl(req.fileUrl());
        d.setIssueDate(req.issueDate());
        d.setExpiryDate(req.expiryDate());
        d.setVerificationStatus("PENDING");
        return documents.save(d);
    }

    @Transactional
    public EmployeeDocument verifyDocument(UUID companyId, UUID documentId, UUID actorId) {
        EmployeeDocument d = documents.findByIdAndCompanyId(documentId, companyId)
                .orElseThrow(() -> new NotFoundException("Document not found: " + documentId));
        d.setVerificationStatus("VERIFIED");
        d.setVerifiedBy(actorId);
        return documents.save(d);
    }

    /** Employee-level KYC/ID-verification approval. status: VERIFIED / REJECTED / PENDING. */
    public Employee verifyKyc(UUID companyId, UUID employeeId, String status, UUID actorId) {
        Employee e = employees.findByIdAndCompanyId(employeeId, companyId)
                .orElseThrow(() -> new NotFoundException("Employee not found: " + employeeId));
        e.setIdVerificationStatus(status != null ? status : "VERIFIED");
        return employees.save(e);
    }

    /** Check-in: creates the day's attendance row if absent (§4.15). */
    @Transactional
    public Attendance checkIn(UUID companyId, AttendanceRequest req) {
        LocalDate date = req.businessDate() != null ? req.businessDate() : LocalDate.now();
        Attendance a = attendance.findByCompanyIdAndEmployeeIdAndBusinessDate(companyId, req.employeeId(), date)
                .orElseGet(() -> {
                    Attendance x = new Attendance();
                    x.setCompanyId(companyId);
                    x.setEmployeeId(req.employeeId());
                    x.setBusinessDate(date);
                    return x;
                });
        if (a.getCheckIn() == null) a.setCheckIn(Instant.now());
        if (req.source() != null) a.setSource(req.source());
        a.setStatus("PRESENT");
        return attendance.save(a);
    }

    @Transactional
    public Attendance checkOut(UUID companyId, AttendanceRequest req) {
        LocalDate date = req.businessDate() != null ? req.businessDate() : LocalDate.now();
        Attendance a = attendance.findByCompanyIdAndEmployeeIdAndBusinessDate(companyId, req.employeeId(), date)
                .orElseThrow(() -> new NotFoundException("No check-in found for the day"));
        a.setCheckOut(Instant.now());
        return attendance.save(a);
    }
}
