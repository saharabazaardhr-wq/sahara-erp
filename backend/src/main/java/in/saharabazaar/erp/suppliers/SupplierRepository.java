package in.saharabazaar.erp.suppliers;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    Optional<Supplier> findByIdAndCompanyId(UUID id, UUID companyId);

    boolean existsByCompanyIdAndCode(UUID companyId, String code);

    // Duplicate-GSTIN guard within company (Blueprint §4.3)
    boolean existsByCompanyIdAndGstin(UUID companyId, String gstin);

    @Query("""
            select s from Supplier s
            where s.companyId = :companyId
              and ( :q is null
                    or lower(s.legalName) like lower(concat('%', :q, '%'))
                    or lower(s.code)      like lower(concat('%', :q, '%'))
                    or s.gstin like concat('%', :q, '%') )
            """)
    Page<Supplier> search(@Param("companyId") UUID companyId,
                         @Param("q") String q,
                         Pageable pageable);
}
