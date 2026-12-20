package in.saharabazaar.erp.returns;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SaleReturnRepository extends JpaRepository<SaleReturn, UUID> {

    Optional<SaleReturn> findByIdAndCompanyId(UUID id, UUID companyId);

    Page<SaleReturn> findByCompanyId(UUID companyId, Pageable pageable);

    @Query(value = "select core.next_document_no(:companyId, :storeId, 'RET')", nativeQuery = true)
    String nextDocumentNo(@Param("companyId") UUID companyId, @Param("storeId") UUID storeId);
}
