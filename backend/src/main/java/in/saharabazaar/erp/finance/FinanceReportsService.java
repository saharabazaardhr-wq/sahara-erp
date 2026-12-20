package in.saharabazaar.erp.finance;

import in.saharabazaar.erp.finance.FinanceReportDtos.*;
import in.saharabazaar.erp.finance.registers.CostCenter;
import in.saharabazaar.erp.finance.registers.CostCenterRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** Finance reports computed from posted journals (General Ledger, Trial Balance, P&L, Balance Sheet, Dashboard). */
@Service
@Transactional(readOnly = true)
public class FinanceReportsService {

    private final JournalLineRepository lines;
    private final AccountRepository accounts;
    private final JournalRepository journals;
    private final CostCenterRepository costCenters;

    public FinanceReportsService(JournalLineRepository lines, AccountRepository accounts,
                                 JournalRepository journals, CostCenterRepository costCenters) {
        this.lines = lines;
        this.accounts = accounts;
        this.journals = journals;
        this.costCenters = costCenters;
    }

    private Map<UUID, Account> accountMap(UUID companyId) {
        Map<UUID, Account> m = new HashMap<>();
        for (Account a : accounts.findByCompanyId(companyId, Pageable.unpaged())) m.put(a.getId(), a);
        return m;
    }

    private static BigDecimal nz(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }

    // ---- Trial Balance ----
    public TrialBalance trialBalance(UUID companyId, LocalDate asOf) {
        Map<UUID, Account> am = accountMap(companyId);
        Map<UUID, BigDecimal> net = new HashMap<>();
        for (JournalLine l : lines.postedUpTo(companyId, asOf))
            net.merge(l.getAccountId(), nz(l.getDebit()).subtract(nz(l.getCredit())), BigDecimal::add);

        List<TrialBalanceRow> rows = new ArrayList<>();
        BigDecimal td = BigDecimal.ZERO, tc = BigDecimal.ZERO;
        for (Map.Entry<UUID, BigDecimal> e : net.entrySet()) {
            Account a = am.get(e.getKey());
            if (a == null) continue;
            BigDecimal bal = e.getValue();
            BigDecimal dr = bal.signum() >= 0 ? bal : BigDecimal.ZERO;
            BigDecimal cr = bal.signum() < 0 ? bal.negate() : BigDecimal.ZERO;
            if (dr.signum() == 0 && cr.signum() == 0) continue;
            rows.add(new TrialBalanceRow(a.getCode(), a.getName(), a.getAccountType(), dr, cr));
            td = td.add(dr); tc = tc.add(cr);
        }
        rows.sort(Comparator.comparing(TrialBalanceRow::code));
        return new TrialBalance(rows, td, tc);
    }

    // ---- General Ledger (one account) ----
    public Ledger generalLedger(UUID companyId, UUID accountId, LocalDate from, LocalDate to) {
        Account a = accounts.findByIdAndCompanyId(accountId, companyId).orElse(null);
        BigDecimal opening = BigDecimal.ZERO;
        for (JournalLine l : lines.beforeForAccount(companyId, accountId, from))
            opening = opening.add(nz(l.getDebit())).subtract(nz(l.getCredit()));

        List<LedgerRow> rows = new ArrayList<>();
        BigDecimal running = opening;
        for (JournalLine l : lines.ledger(companyId, accountId, from, to)) {
            running = running.add(nz(l.getDebit())).subtract(nz(l.getCredit()));
            Journal j = l.getJournal();
            String narr = l.getNarration() != null ? l.getNarration() : j.getNarration();
            rows.add(new LedgerRow(j.getPostingDate(), j.getDocumentNo(), j.getVoucherType(), narr,
                    nz(l.getDebit()), nz(l.getCredit()), running));
        }
        return new Ledger(a != null ? a.getCode() : "", a != null ? a.getName() : "", opening, rows, running);
    }

    // ---- Profit & Loss ----
    public ProfitAndLoss profitAndLoss(UUID companyId, LocalDate from, LocalDate to) {
        Map<UUID, Account> am = accountMap(companyId);
        Map<UUID, BigDecimal> net = new HashMap<>();
        for (JournalLine l : lines.postedBetween(companyId, from, to))
            net.merge(l.getAccountId(), nz(l.getDebit()).subtract(nz(l.getCredit())), BigDecimal::add);

        List<StatementLine> income = new ArrayList<>(), expense = new ArrayList<>();
        BigDecimal ti = BigDecimal.ZERO, te = BigDecimal.ZERO;
        for (Map.Entry<UUID, BigDecimal> e : net.entrySet()) {
            Account a = am.get(e.getKey());
            if (a == null) continue;
            if ("INCOME".equals(a.getAccountType())) {
                BigDecimal amt = e.getValue().negate(); // income is credit-normal
                income.add(new StatementLine(a.getCode(), a.getName(), amt));
                ti = ti.add(amt);
            } else if ("EXPENSE".equals(a.getAccountType())) {
                BigDecimal amt = e.getValue();
                expense.add(new StatementLine(a.getCode(), a.getName(), amt));
                te = te.add(amt);
            }
        }
        income.sort(Comparator.comparing(StatementLine::code));
        expense.sort(Comparator.comparing(StatementLine::code));
        return new ProfitAndLoss(income, ti, expense, te, ti.subtract(te));
    }

    // ---- Balance Sheet ----
    public BalanceSheet balanceSheet(UUID companyId, LocalDate asOf) {
        Map<UUID, Account> am = accountMap(companyId);
        Map<UUID, BigDecimal> net = new HashMap<>();
        for (JournalLine l : lines.postedUpTo(companyId, asOf))
            net.merge(l.getAccountId(), nz(l.getDebit()).subtract(nz(l.getCredit())), BigDecimal::add);

        List<StatementLine> assets = new ArrayList<>(), liab = new ArrayList<>(), eq = new ArrayList<>();
        BigDecimal ta = BigDecimal.ZERO, tl = BigDecimal.ZERO, teq = BigDecimal.ZERO;
        for (Map.Entry<UUID, BigDecimal> e : net.entrySet()) {
            Account a = am.get(e.getKey());
            if (a == null) continue;
            BigDecimal bal = e.getValue();
            switch (a.getAccountType()) {
                case "ASSET" -> { assets.add(new StatementLine(a.getCode(), a.getName(), bal)); ta = ta.add(bal); }
                case "LIABILITY" -> { liab.add(new StatementLine(a.getCode(), a.getName(), bal.negate())); tl = tl.add(bal.negate()); }
                case "EQUITY" -> { eq.add(new StatementLine(a.getCode(), a.getName(), bal.negate())); teq = teq.add(bal.negate()); }
                default -> { }
            }
        }
        assets.sort(Comparator.comparing(StatementLine::code));
        liab.sort(Comparator.comparing(StatementLine::code));
        eq.sort(Comparator.comparing(StatementLine::code));
        return new BalanceSheet(assets, ta, liab, tl, eq, teq);
    }

    // ---- Dashboard ----
    public Dashboard dashboard(UUID companyId) {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);

        BigDecimal cashBank = BigDecimal.ZERO;
        Set<UUID> journalIds = new HashSet<>();
        for (JournalLine l : lines.postedUpTo(companyId, today)) {
            String sl = l.getSubledger();
            if ("CASH".equals(sl) || "BANK".equals(sl))
                cashBank = cashBank.add(nz(l.getDebit())).subtract(nz(l.getCredit()));
            if (l.getJournal() != null) journalIds.add(l.getJournal().getId());
        }

        BigDecimal receivable = BigDecimal.ZERO;
        for (JournalLine l : lines.partyLines(companyId, "CUSTOMER", today))
            receivable = receivable.add(nz(l.getDebit())).subtract(nz(l.getCredit()));
        BigDecimal payable = BigDecimal.ZERO;
        for (JournalLine l : lines.partyLines(companyId, "SUPPLIER", today))
            payable = payable.add(nz(l.getCredit())).subtract(nz(l.getDebit()));

        ProfitAndLoss pl = profitAndLoss(companyId, monthStart, today);
        return new Dashboard(cashBank, receivable, payable,
                pl.totalIncome(), pl.totalExpense(), pl.netProfit(), journalIds.size());
    }

    // ---- Day Book (all vouchers in a range) ----
    public List<DayBookRow> dayBook(UUID companyId, LocalDate from, LocalDate to) {
        List<DayBookRow> out = new ArrayList<>();
        for (Journal j : journals.dayBook(companyId, from, to)) {
            BigDecimal dr = BigDecimal.ZERO, cr = BigDecimal.ZERO;
            for (JournalLine l : j.getLines()) { dr = dr.add(nz(l.getDebit())); cr = cr.add(nz(l.getCredit())); }
            out.add(new DayBookRow(j.getPostingDate(), j.getDocumentNo(), j.getVoucherType(), j.getNarration(), dr, cr));
        }
        return out;
    }

    // ---- GST summary (output vs input tax from TAX-subledger lines) ----
    public GstSummary gstSummary(UUID companyId, LocalDate from, LocalDate to) {
        BigDecimal output = BigDecimal.ZERO, input = BigDecimal.ZERO;
        for (JournalLine l : lines.postedBetween(companyId, from, to)) {
            if (!"TAX".equals(l.getSubledger())) continue;
            output = output.add(nz(l.getCredit()));
            input = input.add(nz(l.getDebit()));
        }
        return new GstSummary(output, input, output.subtract(input));
    }

    // ---- Branch / cost-centre profitability ----
    public List<BranchPnlRow> branchProfitability(UUID companyId, LocalDate from, LocalDate to) {
        Map<UUID, Account> am = accountMap(companyId);
        Map<String, CostCenter> cc = new HashMap<>();
        for (CostCenter c : costCenters.findByCompanyId(companyId)) cc.put(c.getId().toString(), c);

        Map<String, BigDecimal> inc = new HashMap<>(), exp = new HashMap<>();
        for (JournalLine l : lines.postedBetween(companyId, from, to)) {
            if (l.getCostCenterId() == null) continue;
            Account a = am.get(l.getAccountId());
            if (a == null) continue;
            String key = l.getCostCenterId().toString();
            if ("INCOME".equals(a.getAccountType()))
                inc.merge(key, nz(l.getCredit()).subtract(nz(l.getDebit())), BigDecimal::add);
            else if ("EXPENSE".equals(a.getAccountType()))
                exp.merge(key, nz(l.getDebit()).subtract(nz(l.getCredit())), BigDecimal::add);
        }
        Set<String> keys = new HashSet<>(); keys.addAll(inc.keySet()); keys.addAll(exp.keySet());
        List<BranchPnlRow> out = new ArrayList<>();
        for (String k : keys) {
            CostCenter c = cc.get(k);
            BigDecimal i = inc.getOrDefault(k, BigDecimal.ZERO), e = exp.getOrDefault(k, BigDecimal.ZERO);
            out.add(new BranchPnlRow(c != null ? c.getCode() : "?", c != null ? c.getName() : k, i, e, i.subtract(e)));
        }
        out.sort(Comparator.comparing(BranchPnlRow::name));
        return out;
    }

    // ---- Party ledgers (AR / AP list) ----
    public List<PartyRow> partyBalances(UUID companyId, String partyType, LocalDate asOf) {
        Map<UUID, BigDecimal> bal = new HashMap<>();
        for (JournalLine l : lines.partyLines(companyId, partyType, asOf)) {
            if (l.getPartyId() == null) continue;
            BigDecimal v = "CUSTOMER".equals(partyType)
                    ? nz(l.getDebit()).subtract(nz(l.getCredit()))
                    : nz(l.getCredit()).subtract(nz(l.getDebit()));
            bal.merge(l.getPartyId(), v, BigDecimal::add);
        }
        return bal.entrySet().stream()
                .filter(e -> e.getValue().signum() != 0)
                .map(e -> new PartyRow(partyType, e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }
}
