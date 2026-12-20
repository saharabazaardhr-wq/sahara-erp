package in.saharabazaar.erp.hr;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, UUID> {
    List<LeaveBalance> findByCompanyIdAndEmployeeId(UUID companyId, UUID employeeId);
    Optional<LeaveBalance> findByCompanyIdAndEmployeeIdAndLeaveTypeAndYear(
            UUID companyId, UUID employeeId, String leaveType, Integer year);
}
