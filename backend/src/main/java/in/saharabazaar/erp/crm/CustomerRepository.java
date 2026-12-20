package in.saharabazaar.erp.crm;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByIdAndCompanyId(UUID id, UUID companyId);

    Optional<Customer> findByCompanyIdAndMobile(UUID companyId, String mobile);

    @Query("""
            select c from Customer c
            where c.companyId = :companyId
              and ( :q is null
                    or c.mobile like concat('%', :q, '%')
                    or lower(c.name) like lower(concat('%', :q, '%')) )
            """)
    Page<Customer> search(@Param("companyId") UUID companyId, @Param("q") String q, Pageable pageable);
}
