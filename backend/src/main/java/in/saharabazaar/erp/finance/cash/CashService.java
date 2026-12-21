package in.saharabazaar.erp.finance.cash;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.finance.Account;
import in.saharabazaar.erp.finance.AccountRepository;
import in.saharabazaar.erp.finance.Journal;
import in.saharabazaar.erp.finance.JournalService;
import in.saharabazaar.erp.finance.dto.FinanceDtos.CreateJournalRequest;
import in.saharabazaar.erp.finance.cash.CashDtos.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Finance F2 · Module 8 — Cash Management.
 * Cash books (MAIN/PETTY/TILL) per branch, daily cash book with carry-forward,
 * POS till sessions with short/excess + supervisor approval, and cash movements.
 * Every POSTED movement hits the General Ledger exactly once through
 * {@link JournalService#postFromSource} (idempotency key CASH_TXN:&lt;id&gt;).
 */
@Service
public class CashService {

    /** Well-known COA code for the Cash Short/Excess ledger (seeded per company). */
    public static final String SHORT_EXCESS_CODE = "CASH-SHORT-EXCESS";

    private static final Set<String> IN_TYPES =
            Set.of("SALE", "TRANSFER_IN", "PETTY_TOPUP", "OPENING_FLOAT");
    private static final Set<String> OUT_TYPES =
            Set.of("PAYOUT", "DEPOSIT_TO_BANK", "TRANSFER_OUT", "PETTY_EXPENSE");

    private final CashBookRepository books;
    private final CashDayRepository days;
    private final CashTxnRepository txns;
    private final TillSessionRepository tills;
    private final TillDenominationRepository denoms;
    private final AccountRepository accounts;
    private final JournalService journals;

    @PersistenceContext
    private EntityManager em;

    public CashService(CashBookRepository books, CashDayRepository days, CashTxnRepository txns,
                       TillSessionRepository tills, TillDenominationRepository denoms,
                       AccountRepository accounts, JournalService journals) {
        this.books = books; this.days = days; this.txns = txns; this.tills = tills;
        this.denoms = denoms; this.accounts = accounts; this.journals = journals;
    }

    // ───────────────────────── Cash book master ─────────────────────────

    @Transactional(readOnly = true)
    public List<CashBookResponse> listCashBooks(UUID companyId) {
        LocalDate today = LocalDate.now();
        return books.findByCompanyIdOrderByBranchIdAscCodeAsc(companyId).stream()
                .map(b -> CashBookResponse.of(b, txns.balanceOn(b.getId(), today)))
                .toList();
    }

    @Transactional
    public CashBook createCashBook(UUID companyId, UUID actorId, CreateCashBookRequest req) {
        if (!Set.of("MAIN", "PETTY", "TILL").contains(req.bookType()))
            throw new IllegalArgumentException("Invalid bookType: " + req.bookType());
        if (books.existsByCompanyIdAndCode(companyId, req.code()))
            throw new IllegalArgumentException("Cash book code already exists: " + req.code());
        Account gl = accounts.findByIdAndCompanyId(req.glAccountId(), companyId)
                .orElseThrow(() -> new IllegalArgumentException("GL account not found"));
        if (!gl.isPostable())
            throw new IllegalArgumentException("GL account must be postable");

        CashBook b = new CashBook();
        b.setCompanyId(companyId);
        b.setBranchId(req.branchId());
        b.setCode(req.code());
        b.setName(req.name());
        b.setBookType(req.bookType());
        b.setGlAccountId(req.glAccountId());
        b.setImprestLimit(req.imprestLimit());
        b.setCreatedBy(actorId);
        b.setUpdatedBy(actorId);
        return books.save(b);
    }

    // ───────────────────────── Cash movement ─────────────────────────

    @Transactional
    public CashTxn recordMovement(UUID companyId, UUID actorId, CashMovementRequest req) {
        CashBook book = requireBook(companyId, req.cashBookId());
        String type = req.txnType();
        String direction = directionFor(type);
        BigDecimal amount = req.amount();
        if (amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("amount must be greater than zero");
        LocalDate date = req.txnDate() != null ? req.txnDate() : LocalDate.now();
        assertDayOpen(book.getId(), date);

        UUID otherGl = resolveOtherAccountGl(companyId, type, req);

        CashTxn t = new CashTxn();
        t.setCompanyId(companyId);
        t.setCashBookId(book.getId());
        t.setBranchId(book.getBranchId());
        t.setTxnDate(date);
        t.setTxnType(type);
        t.setDirection(direction);
        t.setAmount(amount);
        t.setCounterCashBookId(req.counterCashBookId());
        t.setBankAccountId(req.bankAccountId());
        t.setContraAccountId(req.contraAccountId());
        t.setTillSessionId(req.tillSessionId());
        t.setReferenceNo(req.referenceNo());
        t.setBillPhotoUrl(req.billPhotoUrl());
        t.setNarration(req.narration());
        t.setCreatedBy(actorId);
        t.setUpdatedBy(actorId);
        t = txns.saveAndFlush(t);   // flush to obtain id for the idempotency key

        Journal j = postMovementToGl(companyId, actorId, book, t, otherGl, direction, amount, date);
        t.setJournalId(j.getId());

        // For a book-to-book transfer, mirror an IN row on the counter book so its
        // daily cash book is correct. GL is already posted once above — no re-post.
        if ("TRANSFER_OUT".equals(type) && req.counterCashBookId() != null) {
            CashBook dest = requireBook(companyId, req.counterCashBookId());
            CashTxn mirror = new CashTxn();
            mirror.setCompanyId(companyId);
            mirror.setCashBookId(dest.getId());
            mirror.setBranchId(dest.getBranchId());
            mirror.setTxnDate(date);
            mirror.setTxnType("TRANSFER_IN");
            mirror.setDirection("IN");
            mirror.setAmount(amount);
            mirror.setCounterCashBookId(book.getId());
            mirror.setReferenceNo(req.referenceNo());
            mirror.setNarration(req.narration());
            mirror.setJournalId(j.getId());
            mirror.setCreatedBy(actorId);
            mirror.setUpdatedBy(actorId);
            txns.save(mirror);
        }
        return t;
    }

    /** Builds the two-line GL entry for a movement and posts it idempotently. */
    private Journal postMovementToGl(UUID companyId, UUID actorId, CashBook book, CashTxn t,
                                     UUID otherGl, String direction, BigDecimal amount, LocalDate date) {
        UUID cashGl = book.getGlAccountId();
        CreateJournalRequest.Line debit, credit;
        if ("IN".equals(direction)) {   // cash increases: Dr cash / Cr other
            debit  = glLine(cashGl, amount, true);
            credit = glLine(otherGl, amount, false);
        } else {                         // cash decreases: Dr other / Cr cash
            debit  = glLine(otherGl, amount, true);
            credit = glLine(cashGl, amount, false);
        }
        String narration = t.getTxnType() + (t.getNarration() != null ? " — " + t.getNarration() : "");
        return journals.postFromSource(companyId, actorId, "CASH_TXN", t.getId(),
                "CONTRA", date, book.getBranchId(), narration, List.of(debit, credit));
    }

    // ───────────────────────── Till session ─────────────────────────

    @Transactional
    public TillSession openTill(UUID companyId, UUID actorId, OpenTillRequest req) {
        CashBook book = requireBook(companyId, req.cashBookId());
        if (!"TILL".equals(book.getBookType()))
            throw new IllegalArgumentException("Cash book is not a TILL book");
        TillSession s = new TillSession();
        s.setCompanyId(companyId);
        s.setBranchId(req.branchId());
        s.setCashBookId(book.getId());
        s.setTerminalCode(req.terminalCode());
        s.setCashierId(req.cashierId());
        s.setOpenedAt(Instant.now());
        s.setOpeningFloat(req.openingFloat() != null ? req.openingFloat() : BigDecimal.ZERO);
        s.setStatus("OPEN");
        s.setCreatedBy(actorId);
        s.setUpdatedBy(actorId);
        return tills.save(s);
    }

    @Transactional
    public TillSession closeTill(UUID companyId, UUID actorId, UUID sessionId, CloseTillRequest req) {
        TillSession s = tills.findByIdAndCompanyId(sessionId, companyId)
                .orElseThrow(() -> new NotFoundException("Till session not found: " + sessionId));
        if (!"OPEN".equals(s.getStatus()))
            throw new IllegalArgumentException("Till session is not OPEN (status " + s.getStatus() + ")");

        BigDecimal counted = countedFrom(req);
        // expected = opening float + net cash through this session (sales in − payouts out)
        BigDecimal expected = expected(s.getOpeningFloat(), txns.netForSession(s.getId()));
        s.setExpectedCash(expected);
        s.setCountedCash(counted);
        s.setShortExcess(counted.subtract(expected));   // negative = short, positive = excess
        s.setStatus("COUNTED");
        s.setNotes(req.notes());
        s.setUpdatedBy(actorId);
        tills.save(s);

        // Persist denomination breakdown, if given.
        denoms.deleteByTillSessionId(s.getId());
        if (req.denominations() != null) {
            for (DenomLine d : req.denominations()) {
                if (d.qty() <= 0) continue;
                TillDenomination td = new TillDenomination();
                td.setTillSessionId(s.getId());
                td.setDenom(d.denom());
                td.setQty(d.qty());
                td.setLineAmount(d.denom().multiply(BigDecimal.valueOf(d.qty())));
                denoms.save(td);
            }
        }
        return s;
    }

    @Transactional
    public TillSession approveTill(UUID companyId, UUID actorId, UUID sessionId, ApproveTillRequest req) {
        TillSession s = tills.findByIdAndCompanyId(sessionId, companyId)
                .orElseThrow(() -> new NotFoundException("Till session not found: " + sessionId));
        if (!"COUNTED".equals(s.getStatus()))
            throw new IllegalArgumentException("Till session must be COUNTED before approval (status "
                    + s.getStatus() + ")");
        s.setSupervisorId(actorId);
        s.setApprovedAt(Instant.now());
        s.setUpdatedBy(actorId);
        if (req.notes() != null) s.setNotes(req.notes());

        if (!req.approve()) {
            s.setStatus("REJECTED");
            return tills.save(s);
        }
        s.setStatus("APPROVED");
        tills.save(s);

        // Book the short/excess, if any, through a cash movement so the GL and the
        // till cash book both reflect it. Excess = extra cash in (IN); short = cash out.
        BigDecimal se = s.getShortExcess() != null ? s.getShortExcess() : BigDecimal.ZERO;
        if (se.signum() != 0) {
            Account seLedger = accounts.findByCompanyIdAndCode(companyId, SHORT_EXCESS_CODE)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Seed the '" + SHORT_EXCESS_CODE + "' ledger in the Chart of Accounts first"));
            CashMovementRequest mv = new CashMovementRequest(
                    s.getCashBookId(), "SHORT_EXCESS", se.abs(), LocalDate.now(),
                    null, null, seLedger.getId(), s.getId(), null, null,
                    "Till " + (se.signum() > 0 ? "excess" : "short") + " on close");
            // SHORT_EXCESS direction is derived from the sign here (not in directionFor).
            recordShortExcess(companyId, actorId, requireBook(companyId, s.getCashBookId()),
                    seLedger.getId(), se, s.getId(), mv);
        }
        return tills.save(s);
    }

    /** Posts a till short/excess as its own cash movement (IN for excess, OUT for short). */
    private void recordShortExcess(UUID companyId, UUID actorId, CashBook book, UUID seGl,
                                   BigDecimal shortExcess, UUID sessionId, CashMovementRequest mv) {
        String direction = shortExcess.signum() > 0 ? "IN" : "OUT";
        BigDecimal amount = shortExcess.abs();
        LocalDate date = LocalDate.now();

        CashTxn t = new CashTxn();
        t.setCompanyId(companyId);
        t.setCashBookId(book.getId());
        t.setBranchId(book.getBranchId());
        t.setTxnDate(date);
        t.setTxnType("SHORT_EXCESS");
        t.setDirection(direction);
        t.setAmount(amount);
        t.setContraAccountId(seGl);
        t.setTillSessionId(sessionId);
        t.setNarration(mv.narration());
        t.setCreatedBy(actorId);
        t.setUpdatedBy(actorId);
        t = txns.saveAndFlush(t);

        Journal j = postMovementToGl(companyId, actorId, book, t, seGl, direction, amount, date);
        t.setJournalId(j.getId());
    }

    @Transactional(readOnly = true)
    public TillSessionResponse getTill(UUID companyId, UUID sessionId) {
        TillSession s = tills.findByIdAndCompanyId(sessionId, companyId)
                .orElseThrow(() -> new NotFoundException("Till session not found: " + sessionId));
        return TillSessionResponse.of(s, denoms.findByTillSessionId(s.getId()));
    }

    @Transactional(readOnly = true)
    public List<TillSession> listTills(UUID companyId, UUID branchId) {
        return branchId != null
                ? tills.findByCompanyIdAndBranchIdOrderByOpenedAtDesc(companyId, branchId)
                : tills.findByCompanyIdAndStatusOrderByOpenedAtDesc(companyId, "OPEN");
    }

    // ───────────────────────── Daily cash book ─────────────────────────

    @Transactional(readOnly = true)
    public CashDayResponse getDay(UUID companyId, UUID cashBookId, LocalDate date) {
        requireBook(companyId, cashBookId);
        BigDecimal opening = openingFor(cashBookId, date);
        BigDecimal closing = opening.add(txns.netOnDate(cashBookId, date));
        List<CashTxnResponse> rows = txns.findByCashBookIdAndTxnDateOrderByCreatedAtAsc(cashBookId, date)
                .stream().map(CashTxnResponse::of).toList();
        CashDay existing = days.findByCashBookIdAndBookDate(cashBookId, date).orElse(null);
        String status = existing != null ? existing.getStatus() : "OPEN";
        UUID id = existing != null ? existing.getId() : null;
        return new CashDayResponse(id, cashBookId, date, opening, closing, status, rows);
    }

    @Transactional
    public CashDay lockDay(UUID companyId, UUID actorId, LockDayRequest req) {
        requireBook(companyId, req.cashBookId());
        BigDecimal opening = openingFor(req.cashBookId(), req.bookDate());
        BigDecimal closing = opening.add(txns.netOnDate(req.cashBookId(), req.bookDate()));
        CashDay d = days.findByCashBookIdAndBookDate(req.cashBookId(), req.bookDate())
                .orElseGet(CashDay::new);
        if ("LOCKED".equals(d.getStatus()))
            throw new IllegalArgumentException("Day already locked");
        d.setCompanyId(companyId);
        d.setCashBookId(req.cashBookId());
        d.setBookDate(req.bookDate());
        d.setOpeningBalance(opening);
        d.setClosingBalance(closing);
        d.setStatus("LOCKED");
        d.setLockedBy(actorId);
        d.setLockedAt(Instant.now());
        return days.save(d);
    }

    @Transactional
    public CashDay reopenDay(UUID companyId, UUID actorId, LockDayRequest req) {
        CashDay d = days.findByCashBookIdAndBookDate(req.cashBookId(), req.bookDate())
                .orElseThrow(() -> new NotFoundException("No locked day to reopen"));
        if (!companyId.equals(d.getCompanyId()))
            throw new NotFoundException("No locked day to reopen");
        d.setStatus("OPEN");
        d.setLockedBy(null);
        d.setLockedAt(null);
        return days.save(d);
    }

    // ───────────────────────── helpers ─────────────────────────

    private CashBook requireBook(UUID companyId, UUID cashBookId) {
        return books.findByIdAndCompanyId(cashBookId, companyId)
                .orElseThrow(() -> new NotFoundException("Cash book not found: " + cashBookId));
    }

    private void assertDayOpen(UUID cashBookId, LocalDate date) {
        days.findByCashBookIdAndBookDate(cashBookId, date)
                .filter(d -> "LOCKED".equals(d.getStatus()))
                .ifPresent(d -> { throw new IllegalArgumentException(
                        "Cash book day " + date + " is locked; reopen it to post"); });
    }

    /** Opening balance = prior locked day's closing, else running balance up to the day before. */
    private BigDecimal openingFor(UUID cashBookId, LocalDate date) {
        return days.findTopByCashBookIdAndBookDateLessThanOrderByBookDateDesc(cashBookId, date)
                .map(CashDay::getClosingBalance)
                .filter(b -> b != null)
                .orElseGet(() -> txns.balanceOn(cashBookId, date.minusDays(1)));
    }

    /** Expected drawer cash at close = opening float + net cash through the session. */
    static BigDecimal expected(BigDecimal openingFloat, BigDecimal netThroughSession) {
        return (openingFloat != null ? openingFloat : BigDecimal.ZERO)
                .add(netThroughSession != null ? netThroughSession : BigDecimal.ZERO);
    }

    static String directionFor(String txnType) {
        if (IN_TYPES.contains(txnType)) return "IN";
        if (OUT_TYPES.contains(txnType)) return "OUT";
        if ("ADJUSTMENT".equals(txnType)) return "IN";
        throw new IllegalArgumentException("Unknown or non-direct txnType: " + txnType);
    }

    private UUID resolveOtherAccountGl(UUID companyId, String type, CashMovementRequest req) {
        if ("DEPOSIT_TO_BANK".equals(type)) {
            if (req.bankAccountId() == null)
                throw new IllegalArgumentException("bankAccountId required for DEPOSIT_TO_BANK");
            return bankGlAccount(companyId, req.bankAccountId());
        }
        if (req.counterCashBookId() != null) {
            return requireBook(companyId, req.counterCashBookId()).getGlAccountId();
        }
        if (req.contraAccountId() != null) {
            Account a = accounts.findByIdAndCompanyId(req.contraAccountId(), companyId)
                    .orElseThrow(() -> new IllegalArgumentException("contraAccountId not found"));
            return a.getId();
        }
        throw new IllegalArgumentException(
                "Provide counterCashBookId, bankAccountId, or contraAccountId for " + type);
    }

    /** Reads fin.bank_account.gl_account_id (BankAccount entity arrives in Module 9). */
    private UUID bankGlAccount(UUID companyId, UUID bankAccountId) {
        Object gl = em.createNativeQuery(
                        "select gl_account_id from fin.bank_account where id = :id and company_id = :co")
                .setParameter("id", bankAccountId)
                .setParameter("co", companyId)
                .getResultStream().findFirst().orElse(null);
        if (gl == null) throw new IllegalArgumentException("Bank account not found: " + bankAccountId);
        return (UUID) gl;
    }

    static BigDecimal countedFrom(CloseTillRequest req) {
        if (req.denominations() != null && !req.denominations().isEmpty()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (DenomLine d : req.denominations())
                sum = sum.add(d.denom().multiply(BigDecimal.valueOf(Math.max(d.qty(), 0))));
            return sum;
        }
        if (req.countedCash() != null) return req.countedCash();
        throw new IllegalArgumentException("Provide countedCash or a denomination breakdown");
    }

    static CreateJournalRequest.Line glLine(UUID accountId, BigDecimal amount, boolean debit) {
        return new CreateJournalRequest.Line(accountId, null,
                debit ? amount : null, debit ? null : amount, null, null, null, null);
    }
}
