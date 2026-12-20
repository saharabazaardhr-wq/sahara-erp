package in.saharabazaar.erp.maintenance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface BreakdownTicketRepository extends JpaRepository<BreakdownTicket, UUID> {
    Optional<BreakdownTicket> findByIdAndCompanyId(UUID id, UUID companyId);
    Page<BreakdownTicket> findByCompanyId(UUID companyId, Pageable pageable);

    @Query(value = "select core.next_document_no(:companyId, null, 'BRK')", nativeQuery = true)
    String nextTicketNo(@Param("companyId") UUID companyId);
}
