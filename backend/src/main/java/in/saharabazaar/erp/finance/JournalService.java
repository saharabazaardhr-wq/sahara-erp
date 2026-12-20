package in.saharabazaar.erp.finance;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.finance.dto.FinanceDtos.CreateJournalRequest;
import in.saharabazaar.erp.finance.period.FinPeriod;
import in.saharabazaar.erp.finance.period.FinPeriodRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class JournalService {

    private final JournalRepository repository;
    private final FinPeriodRepository periods;

    @PersistenceContext
    private EntityManager em;

    public JournalService(JournalRepository repository, FinPeriodRepository periods) {
        this.repository = repository;
        this.periods = periods;
    }

    /** Auto-link a journal to the financial period that covers its posting date (enables period lock). */
    private UUID periodFor(UUID companyId, java.time.LocalDate date) {
        List<FinPeriod> covering = periods.findCovering(companyId, date);
        return covering.isEmpty() ? null : covering.get(0).getId();
    }

    @Transactional(readOnly = true)
    public Page<Journal> list(UUID companyId, Pageable pageable) {
        return repository.findByCompanyId(companyId, pageable);
    }

    @Transactional(readOnly = true)
    public Journal get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Journal not found: " + id));
    }

    @Transactional
    public Journal create(UUID companyId, UUID actorId, CreateJournalRequest req) {
        Journal j = new Journal();
        j.setCompanyId(companyId);
        j.setDocumentNo(repository.nextDocumentNo(companyId));
        j.setVoucherType(req.voucherType());
        if (req.documentDate() != null) j.setDocumentDate(req.documentDate());
        if (req.postingDate() != null) j.setPostingDate(req.postingDate());
        j.setPeriodId(req.periodId());
        j.setNarration(req.narration());
        j.setSourceType(req.sourceType());
        j.setSourceId(req.sourceId());
        j.setStatus("DRAFT");
        j.setMakerId(actorId);
        j.setCreatedBy(actorId);
        j.setUpdatedBy(actorId);

        int lineNo = 1;
        for (CreateJournalRequest.Line l : req.lines()) {
            JournalLine line = new JournalLine();
            line.setLineNo(lineNo++);
            line.setAccountId(l.accountId());
            line.setCostCenterId(l.costCenterId());
            line.setDebit(nz(l.debit()));
            line.setCredit(nz(l.credit()));
            line.setSubledger(l.subledger());
            line.setPartyType(l.partyType());
            line.setPartyId(l.partyId());
            line.setNarration(l.narration());
            j.addLine(line);
        }
        return repository.save(j);
    }

    /**
     * Post the journal via the DB function fin.post_journal, which enforces the
     * double-entry balance (debit = credit) and the open-period rule (§4.14).
     * An unbalanced or locked-period journal raises and the transaction rolls back.
     */
    @Transactional
    public Journal post(UUID companyId, UUID id, UUID checkerId) {
        Journal j = get(companyId, id);
        em.flush();
        em.createNativeQuery("select fin.post_journal(:id, :checker)")
                .setParameter("id", j.getId())
                .setParameter("checker", checkerId)
                .getSingleResult();
        em.refresh(j);
        return j;
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
