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
        java.time.LocalDate postDate = req.postingDate() != null ? req.postingDate() : java.time.LocalDate.now();
        j.setPostingDate(postDate);
        // Auto-link to the financial period covering the posting date (enables period lock).
        j.setPeriodId(req.periodId() != null ? req.periodId() : periodFor(companyId, postDate));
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

    /**
     * Reversal-based correction (§core rule 6): posts a new balanced journal with
     * debit/credit swapped, linked to the original. The original stays immutable.
     */
    @Transactional
    public Journal reverse(UUID companyId, UUID id, UUID actorId) {
        Journal orig = get(companyId, id);
        if (!"POSTED".equals(orig.getStatus()))
            throw new IllegalStateException("Only a POSTED voucher can be reversed");

        Journal r = new Journal();
        r.setCompanyId(companyId);
        r.setDocumentNo(repository.nextDocumentNo(companyId));
        r.setVoucherType("REVERSAL");
        java.time.LocalDate today = java.time.LocalDate.now();
        r.setPostingDate(today);
        r.setPeriodId(periodFor(companyId, today));
        r.setNarration("Reversal of " + orig.getDocumentNo()
                + (orig.getNarration() != null ? " — " + orig.getNarration() : ""));
        r.setSourceType("REVERSAL");
        r.setSourceId(orig.getId());
        r.setStatus("DRAFT");
        r.setMakerId(actorId);
        r.setCreatedBy(actorId);
        r.setUpdatedBy(actorId);

        int lineNo = 1;
        for (JournalLine o : orig.getLines()) {
            JournalLine line = new JournalLine();
            line.setLineNo(lineNo++);
            line.setAccountId(o.getAccountId());
            line.setCostCenterId(o.getCostCenterId());
            line.setDebit(nz(o.getCredit()));   // swapped
            line.setCredit(nz(o.getDebit()));   // swapped
            line.setSubledger(o.getSubledger());
            line.setPartyType(o.getPartyType());
            line.setPartyId(o.getPartyId());
            line.setNarration("Reversal");
            r.addLine(line);
        }
        Journal saved = repository.save(r);
        em.flush();
        em.createNativeQuery("select fin.post_journal(:id, :checker)")
                .setParameter("id", saved.getId())
                .setParameter("checker", actorId)
                .getSingleResult();
        em.refresh(saved);
        return saved;
    }

    /**
     * Shared idempotent GL posting for sub-ledgers (F2 cash / payments / bank).
     * A source event (e.g. a cash movement) posts AT MOST ONE journal: the
     * idempotency key is {@code <sourceType>:<sourceId>}. If a journal already
     * exists for that key, it is returned unchanged (safe to retry). Otherwise a
     * balanced journal is created, tagged with the branch, and posted via
     * {@code fin.post_journal} (Dr=Cr + open-period enforced in the DB).
     *
     * Built once here and reused by every F2 module so money never posts twice.
     */
    @Transactional
    public Journal postFromSource(UUID companyId, UUID actorId, String sourceType, UUID sourceId,
                                  String voucherType, java.time.LocalDate postingDate, UUID branchId,
                                  String narration, List<CreateJournalRequest.Line> lines) {
        String idem = sourceType + ":" + sourceId;
        var existing = repository.findByCompanyIdAndIdempotencyKey(companyId, idem);
        if (existing.isPresent()) return existing.get();   // already posted — no double hit

        java.time.LocalDate date = postingDate != null ? postingDate : java.time.LocalDate.now();
        CreateJournalRequest req = new CreateJournalRequest(
                voucherType, date, date, null, narration, sourceType, sourceId, lines);
        Journal j = create(companyId, actorId, req);
        j.setIdempotencyKey(idem);
        j.setBranchId(branchId);
        em.flush();
        em.createNativeQuery("select fin.post_journal(:id, :checker)")
                .setParameter("id", j.getId())
                .setParameter("checker", actorId)
                .getSingleResult();
        em.refresh(j);
        return j;
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
