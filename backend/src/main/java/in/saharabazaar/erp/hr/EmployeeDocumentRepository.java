package in.saharabazaar.erp.hr;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, UUID> {

    List<EmployeeDocument> findByCompanyIdAndEmployeeIdOrderByUploadedAtDesc(UUID companyId, UUID employeeId);

    Optional<EmployeeDocument> findByIdAndCompanyId(UUID id, UUID companyId);
}
