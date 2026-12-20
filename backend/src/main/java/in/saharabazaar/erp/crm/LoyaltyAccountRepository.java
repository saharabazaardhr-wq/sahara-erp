package in.saharabazaar.erp.crm;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LoyaltyAccountRepository extends JpaRepository<LoyaltyAccount, UUID> {
    Optional<LoyaltyAccount> findByCompanyIdAndCustomerId(UUID companyId, UUID customerId);
}
