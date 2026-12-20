package in.saharabazaar.erp.payroll;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, UUID> {
    List<SalaryStructure> findByCompanyId(UUID companyId);
    Optional<SalaryStructure> findByCompanyIdAndEmployeeId(UUID companyId, UUID employeeId);
}
