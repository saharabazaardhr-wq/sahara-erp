package in.saharabazaar.erp.hr;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {
    Optional<Attendance> findByCompanyIdAndEmployeeIdAndBusinessDate(
            UUID companyId, UUID employeeId, LocalDate businessDate);

    Page<Attendance> findByCompanyId(UUID companyId, Pageable pageable);

    Page<Attendance> findByCompanyIdAndBusinessDate(UUID companyId, LocalDate businessDate, Pageable pageable);

    long countByCompanyIdAndBusinessDateAndStatus(UUID companyId, LocalDate businessDate, String status);

    // Monthly sheet: all attendance in a date range (month-bounded, no paging needed)
    List<Attendance> findByCompanyIdAndBusinessDateBetweenOrderByBusinessDateAsc(
            UUID companyId, LocalDate from, LocalDate to);

    // Payroll link: count an employee's present days in a month
    long countByCompanyIdAndEmployeeIdAndBusinessDateBetweenAndStatus(
            UUID companyId, UUID employeeId, LocalDate from, LocalDate to, String status);

    // Is attendance maintained at all this month?
    long countByCompanyIdAndBusinessDateBetween(UUID companyId, LocalDate from, LocalDate to);
}
