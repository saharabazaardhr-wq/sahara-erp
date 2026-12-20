package in.saharabazaar.erp.catalogue;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Data access for {@link Product}. All reads are company-scoped
 * (multi-tenant/multi-store safety, Blueprint §3).
 */
public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findByIdAndCompanyId(UUID id, UUID companyId);

    boolean existsByCompanyIdAndSku(UUID companyId, String sku);

    @Query("""
            select p from Product p
            where p.companyId = :companyId
              and ( :q is null
                    or lower(p.name) like lower(concat('%', :q, '%'))
                    or lower(p.sku)  like lower(concat('%', :q, '%')) )
            """)
    Page<Product> search(@Param("companyId") UUID companyId,
                         @Param("q") String q,
                         Pageable pageable);
}
