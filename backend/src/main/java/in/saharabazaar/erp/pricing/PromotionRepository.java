package in.saharabazaar.erp.pricing;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PromotionRepository extends JpaRepository<Promotion, UUID> {

    Optional<Promotion> findByIdAndCompanyId(UUID id, UUID companyId);

    boolean existsByCompanyIdAndCode(UUID companyId, String code);

    Page<Promotion> findByCompanyId(UUID companyId, Pageable pageable);

    /** Promotions in effect at an instant (ACTIVE and within the date window). */
    @Query("""
            select p from Promotion p
            where p.companyId = :companyId
              and p.status = 'ACTIVE'
              and p.startAt <= :at
              and ( p.endAt is null or p.endAt >= :at )
            order by p.stackingPriority asc
            """)
    List<Promotion> findActive(@Param("companyId") UUID companyId, @Param("at") Instant at);
}
