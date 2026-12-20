package in.saharabazaar.erp.hr;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    Optional<Employee> findByIdAndCompanyId(UUID id, UUID companyId);

    boolean existsByCompanyIdAndEmpCode(UUID companyId, String empCode);

    long countByCompanyId(UUID companyId);

    long countByCompanyIdAndEmploymentStatus(UUID companyId, String employmentStatus);

    @Query("""
            select e from Employee e
            where e.companyId = :companyId
              and ( :q is null
                    or lower(e.fullName) like lower(concat('%', :q, '%'))
                    or lower(e.empCode) like lower(concat('%', :q, '%')) )
            """)
    Page<Employee> search(@Param("companyId") UUID companyId, @Param("q") String q, Pageable pageable);
}
