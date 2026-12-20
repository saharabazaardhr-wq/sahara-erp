package in.saharabazaar.erp.maintenance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface IncidentRepository extends JpaRepository<Incident, UUID> {
    Optional<Incident> findByIdAndCompanyId(UUID id, UUID companyId);
    Page<Incident> findByCompanyId(UUID companyId, Pageable pageable);

    @Query(value = "select core.next_document_no(:companyId, null, 'INC')", nativeQuery = true)
    String nextIncidentNo(@Param("companyId") UUID companyId);
}
