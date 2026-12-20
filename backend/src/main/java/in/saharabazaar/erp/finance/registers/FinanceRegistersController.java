package in.saharabazaar.erp.finance.registers;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.finance.JournalLine;
import in.saharabazaar.erp.finance.JournalLineRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/** Finance registers CRUD — F4 TDS, F5 Fixed Assets, F6 Loan/CC, F7 Budget + budget-vs-actual. */
@RestController
@RequestMapping("/api/v1/finance")
public class FinanceRegistersController {

    private final BudgetRepository budgets;
    private final LoanRepository loans;
    private final TdsEntryRepository tds;
    private final FixedAssetRepository assets;
    private final CostCenterRepository costCenters;
    private final JournalLineRepository lines;

    public FinanceRegistersController(BudgetRepository budgets, LoanRepository loans, TdsEntryRepository tds,
                                      FixedAssetRepository assets, CostCenterRepository costCenters,
                                      JournalLineRepository lines) {
        this.budgets = budgets; this.loans = loans; this.tds = tds;
        this.assets = assets; this.costCenters = costCenters; this.lines = lines;
    }

    private static BigDecimal nz(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }

    // ---------- Cost centers (read + create) ----------
    @GetMapping("/cost-centers")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<CostCenter> listCostCenters(@AuthenticationPrincipal Jwt jwt) {
        return costCenters.findByCompanyId(JwtClaims.companyId(jwt));
    }

    public record CostCenterReq(String code, String name, UUID storeId) {}
    @PostMapping("/cost-centers")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public CostCenter createCostCenter(@AuthenticationPrincipal Jwt jwt, @RequestBody CostCenterReq r) {
        CostCenter c = new CostCenter();
        c.setId(UUID.randomUUID()); c.setCompanyId(JwtClaims.companyId(jwt));
        c.setCode(r.code()); c.setName(r.name()); c.setStoreId(r.storeId());
        return costCenters.save(c);
    }

    // ---------- Budget ----------
    @GetMapping("/budgets")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<Budget> listBudgets(@AuthenticationPrincipal Jwt jwt) {
        return budgets.findByCompanyId(JwtClaims.companyId(jwt));
    }

    public record BudgetReq(UUID accountId, String periodCode, BigDecimal amount, String note) {}
    @PostMapping("/budgets")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public Budget createBudget(@AuthenticationPrincipal Jwt jwt, @RequestBody BudgetReq r) {
        Budget b = new Budget();
        b.setId(UUID.randomUUID()); b.setCompanyId(JwtClaims.companyId(jwt));
        b.setAccountId(r.accountId()); b.setPeriodCode(r.periodCode());
        b.setAmount(nz(r.amount())); b.setNote(r.note());
        return budgets.save(b);
    }

    public record BudgetActualRow(UUID accountId, String periodCode, BigDecimal budget, BigDecimal actual, BigDecimal variance) {}
    @GetMapping("/budget-vs-actual")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<BudgetActualRow> budgetVsActual(@AuthenticationPrincipal Jwt jwt, @RequestParam String period) {
        UUID companyId = JwtClaims.companyId(jwt);
        LocalDate from, to;
        try { YearMonth ym = YearMonth.parse(period.trim().substring(0, 7)); from = ym.atDay(1); to = ym.atEndOfMonth(); }
        catch (Exception e) { from = LocalDate.now().withDayOfMonth(1); to = LocalDate.now(); }
        Map<UUID, BigDecimal> actual = new HashMap<>();
        for (JournalLine l : lines.postedBetween(companyId, from, to))
            actual.merge(l.getAccountId(), nz(l.getDebit()).subtract(nz(l.getCredit())), BigDecimal::add);
        List<BudgetActualRow> out = new ArrayList<>();
        for (Budget b : budgets.findByCompanyId(companyId)) {
            if (!period.equals(b.getPeriodCode())) continue;
            BigDecimal act = actual.getOrDefault(b.getAccountId(), BigDecimal.ZERO).abs();
            out.add(new BudgetActualRow(b.getAccountId(), b.getPeriodCode(), b.getAmount(), act, b.getAmount().subtract(act)));
        }
        return out;
    }

    // ---------- Loan / CC ----------
    @GetMapping("/loans")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<Loan> listLoans(@AuthenticationPrincipal Jwt jwt) {
        return loans.findByCompanyId(JwtClaims.companyId(jwt));
    }

    public record LoanReq(String lender, String loanType, String accountNo, BigDecimal principal,
                          BigDecimal interestRate, LocalDate startDate, Integer tenureMonths,
                          BigDecimal emi, BigDecimal outstanding) {}
    @PostMapping("/loans")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public Loan createLoan(@AuthenticationPrincipal Jwt jwt, @RequestBody LoanReq r) {
        Loan l = new Loan();
        l.setId(UUID.randomUUID()); l.setCompanyId(JwtClaims.companyId(jwt));
        l.setLender(r.lender()); l.setLoanType(r.loanType() != null ? r.loanType() : "TERM");
        l.setAccountNo(r.accountNo()); l.setPrincipal(nz(r.principal()));
        l.setInterestRate(nz(r.interestRate())); l.setStartDate(r.startDate());
        l.setTenureMonths(r.tenureMonths()); l.setEmi(nz(r.emi()));
        l.setOutstanding(r.outstanding() != null ? r.outstanding() : nz(r.principal()));
        return loans.save(l);
    }

    // ---------- TDS / TCS ----------
    @GetMapping("/tds")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<TdsEntry> listTds(@AuthenticationPrincipal Jwt jwt) {
        return tds.findByCompanyId(JwtClaims.companyId(jwt));
    }

    public record TdsReq(String partyName, String pan, String section, BigDecimal baseAmount,
                         BigDecimal tdsRate, LocalDate deductedOn, String challanNo) {}
    @PostMapping("/tds")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public TdsEntry createTds(@AuthenticationPrincipal Jwt jwt, @RequestBody TdsReq r) {
        TdsEntry t = new TdsEntry();
        t.setId(UUID.randomUUID()); t.setCompanyId(JwtClaims.companyId(jwt));
        t.setPartyName(r.partyName()); t.setPan(r.pan()); t.setSection(r.section());
        t.setBaseAmount(nz(r.baseAmount())); t.setTdsRate(nz(r.tdsRate()));
        BigDecimal amt = nz(r.baseAmount()).multiply(nz(r.tdsRate())).divide(BigDecimal.valueOf(100));
        t.setTdsAmount(amt); t.setDeductedOn(r.deductedOn()); t.setChallanNo(r.challanNo());
        return tds.save(t);
    }

    // ---------- Fixed assets ----------
    @GetMapping("/fixed-assets")
    @PreAuthorize("hasAuthority('SCOPE_finance.read')")
    public List<FixedAsset> listAssets(@AuthenticationPrincipal Jwt jwt) {
        return assets.findByCompanyId(JwtClaims.companyId(jwt));
    }

    public record AssetReq(String code, String name, String category, LocalDate capitalizedOn, BigDecimal cost,
                           String depreciationMethod, Integer usefulLifeMonths, BigDecimal salvageValue) {}
    @PostMapping("/fixed-assets")
    @PreAuthorize("hasAuthority('SCOPE_finance.write')")
    public FixedAsset createAsset(@AuthenticationPrincipal Jwt jwt, @RequestBody AssetReq r) {
        FixedAsset a = new FixedAsset();
        a.setId(UUID.randomUUID()); a.setCompanyId(JwtClaims.companyId(jwt));
        a.setCode(r.code()); a.setName(r.name()); a.setCategory(r.category());
        a.setCapitalizedOn(r.capitalizedOn()); a.setCost(nz(r.cost()));
        a.setDepreciationMethod(r.depreciationMethod()); a.setUsefulLifeMonths(r.usefulLifeMonths());
        a.setSalvageValue(nz(r.salvageValue()));
        return assets.save(a);
    }
}
