package in.saharabazaar.erp.ops;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface WastageRepository extends JpaRepository<Wastage, UUID> {

    Optional<Wastage> findByIdAndCompanyId(UUID id, UUID companyId);

    Page<Wastage> findByCompanyId(UUID companyId, Pageable pageable);

    @Query(value = "select core.next_document_no(:companyId, :storeId, 'WST')", nativeQuery = true)
    String nextDocumentNo(@Param("companyId") UUID companyId, @Param("storeId") UUID storeId);
}
