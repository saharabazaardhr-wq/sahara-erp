package in.saharabazaar.erp.analytics;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AnomalyEventRepository extends JpaRepository<AnomalyEvent, UUID> {

    Optional<AnomalyEvent> findByIdAndCompanyId(UUID id, UUID companyId);

    @Query("""
            select a from AnomalyEvent a
            where a.companyId = :companyId
              and ( :status is null or a.status = :status )
            order by a.createdAt desc
            """)
    Page<AnomalyEvent> search(@Param("companyId") UUID companyId,
                             @Param("status") String status,
                             Pageable pageable);
}
