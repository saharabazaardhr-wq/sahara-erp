package in.saharabazaar.erp.dashboard;

import in.saharabazaar.erp.compliance.ComplianceObligationRepository;
import in.saharabazaar.erp.dashboard.DashboardDtos.DashboardSummary;
import in.saharabazaar.erp.hr.AttendanceRepository;
import in.saharabazaar.erp.hr.EmployeeRepository;
import in.saharabazaar.erp.hr.LeaveApplicationRepository;
import in.saharabazaar.erp.payroll.StaffAdvanceRepository;
import in.saharabazaar.erp.recruitment.JobRequisitionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
public class DashboardService {

    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final LeaveApplicationRepository leaves;
    private final JobRequisitionRepository requisitions;
    private final StaffAdvanceRepository advances;
    private final ComplianceObligationRepository obligations;

    public DashboardService(EmployeeRepository employees, AttendanceRepository attendance,
                            LeaveApplicationRepository leaves, JobRequisitionRepository requisitions,
                            StaffAdvanceRepository advances, ComplianceObligationRepository obligations) {
        this.employees = employees;
        this.attendance = attendance;
        this.leaves = leaves;
        this.requisitions = requisitions;
        this.advances = advances;
        this.obligations = obligations;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary(UUID companyId) {
        LocalDate today = LocalDate.now();
        return new DashboardSummary(
                employees.countByCompanyId(companyId),
                employees.countByCompanyIdAndEmploymentStatus(companyId, "ACTIVE"),
                employees.countByCompanyIdAndEmploymentStatus(companyId, "ON_LEAVE"),
                attendance.countByCompanyIdAndBusinessDateAndStatus(companyId, today, "PRESENT"),
                attendance.countByCompanyIdAndBusinessDateAndStatus(companyId, today, "ABSENT"),
                attendance.countByCompanyIdAndBusinessDateAndStatus(companyId, today, "LATE"),
                attendance.countByCompanyIdAndBusinessDateAndStatus(companyId, today, "LEAVE"),
                requisitions.countByCompanyIdAndStatus(companyId, "APPROVED"),
                leaves.countByCompanyIdAndStatus(companyId, "REQUESTED"),
                advances.countByCompanyIdAndStatus(companyId, "REQUESTED"),
                obligations.countByCompanyIdAndStatus(companyId, "RED"),
                obligations.countByCompanyIdAndStatus(companyId, "AMBER"));
    }
}
