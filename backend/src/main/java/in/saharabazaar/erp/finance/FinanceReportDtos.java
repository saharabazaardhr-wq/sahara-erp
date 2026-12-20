package in.saharabazaar.erp.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Read-only report shapes computed from posted journals. */
public final class FinanceReportDtos {
    private FinanceReportDtos() {}

    public record TrialBalanceRow(String code, String name, String accountType,
                                  BigDecimal debit, BigDecimal credit) {}

    public record TrialBalance(List<TrialBalanceRow> rows, BigDecimal totalDebit, BigDecimal totalCredit) {}

    public record LedgerRow(LocalDate date, String documentNo, String voucherType, String narration,
                            BigDecimal debit, BigDecimal credit, BigDecimal balance) {}

    public record Ledger(String code, String name, BigDecimal opening, List<LedgerRow> rows, BigDecimal closing) {}

    public record StatementLine(String code, String name, BigDecimal amount) {}

    public record ProfitAndLoss(List<StatementLine> income, BigDecimal totalIncome,
                                List<StatementLine> expense, BigDecimal totalExpense,
                                BigDecimal netProfit) {}

    public record BalanceSheet(List<StatementLine> assets, BigDecimal totalAssets,
                               List<StatementLine> liabilities, BigDecimal totalLiabilities,
                               List<StatementLine> equity, BigDecimal totalEquity) {}

    public record PartyRow(String partyType, java.util.UUID partyId, BigDecimal balance) {}

    public record Dashboard(BigDecimal cashAndBank, BigDecimal receivable, BigDecimal payable,
                            BigDecimal incomeMtd, BigDecimal expenseMtd, BigDecimal netMtd,
                            long postedJournals) {}

    public record DayBookRow(LocalDate date, String documentNo, String voucherType, String narration,
                             BigDecimal debit, BigDecimal credit) {}

    public record GstSummary(BigDecimal outputTax, BigDecimal inputTax, BigDecimal netPayable) {}

    public record BranchPnlRow(String code, String name, BigDecimal income, BigDecimal expense, BigDecimal profit) {}
}
