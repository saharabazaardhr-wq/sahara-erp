package in.saharabazaar.erp.crm;

import in.saharabazaar.erp.common.NotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Loyalty points (§4.10). Earn/redeem write the append-only ledger; a DB
 * trigger maintains the account balance, so we reload the account to report it.
 */
@Service
public class LoyaltyService {

    private final LoyaltyAccountRepository accounts;
    private final LoyaltyLedgerRepository ledger;

    @PersistenceContext
    private EntityManager em;

    public LoyaltyService(LoyaltyAccountRepository accounts, LoyaltyLedgerRepository ledger) {
        this.accounts = accounts;
        this.ledger = ledger;
    }

    @Transactional
    public LoyaltyAccount getOrCreateAccount(UUID companyId, UUID customerId) {
        return accounts.findByCompanyIdAndCustomerId(companyId, customerId)
                .orElseGet(() -> {
                    LoyaltyAccount a = new LoyaltyAccount();
                    a.setCompanyId(companyId);
                    a.setCustomerId(customerId);
                    a.setPointsBalance(BigDecimal.ZERO);
                    return accounts.save(a);
                });
    }

    @Transactional(readOnly = true)
    public LoyaltyAccount balance(UUID companyId, UUID customerId) {
        return accounts.findByCompanyIdAndCustomerId(companyId, customerId)
                .orElseThrow(() -> new NotFoundException("No loyalty account for customer: " + customerId));
    }

    @Transactional
    public LoyaltyAccount earn(UUID companyId, UUID customerId, BigDecimal points,
                               String sourceType, UUID sourceId, String reason, UUID actorId) {
        LoyaltyAccount acct = getOrCreateAccount(companyId, customerId);
        writeLedger(acct.getId(), "EARN", points.abs(), sourceType, sourceId, reason, actorId);
        em.refresh(acct);   // reload trigger-updated balance from the DB
        return acct;
    }

    @Transactional
    public LoyaltyAccount redeem(UUID companyId, UUID customerId, BigDecimal points,
                                 String sourceType, UUID sourceId, String reason, UUID actorId) {
        LoyaltyAccount acct = getOrCreateAccount(companyId, customerId);
        if (acct.getPointsBalance().compareTo(points.abs()) < 0) {
            throw new IllegalArgumentException("Insufficient loyalty points: balance "
                    + acct.getPointsBalance() + ", requested " + points.abs());
        }
        writeLedger(acct.getId(), "REDEEM", points.abs().negate(), sourceType, sourceId, reason, actorId);
        em.refresh(acct);
        return acct;
    }

    private void writeLedger(UUID accountId, String type, BigDecimal signedPoints,
                             String sourceType, UUID sourceId, String reason, UUID actorId) {
        LoyaltyLedger l = new LoyaltyLedger();
        l.setAccountId(accountId);
        l.setEntryType(type);
        l.setPoints(signedPoints);
        l.setSourceType(sourceType);
        l.setSourceId(sourceId);
        l.setReason(reason);
        l.setCreatedBy(actorId);
        ledger.saveAndFlush(l);   // flush so the balance trigger fires before reload
    }
}
