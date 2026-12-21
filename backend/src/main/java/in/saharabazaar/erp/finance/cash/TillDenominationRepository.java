package in.saharabazaar.erp.finance.cash;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TillDenominationRepository extends JpaRepository<TillDenomination, UUID> {
    List<TillDenomination> findByTillSessionId(UUID tillSessionId);
    void deleteByTillSessionId(UUID tillSessionId);
}
