package in.saharabazaar.erp.finance.cash;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Request/response records for Finance F2 · Module 8 (Cash Management). */
public final class CashDtos {
    private CashDtos() {}

    // ---- Cash book master ----
    public record CreateCashBookRequest(
            @NotNull UUID branchId,
            @NotBlank String code,
            @NotBlank String name,
            @NotBlank String bookType,          // MAIN, PETTY, TILL
            @NotNull UUID glAccountId,
            BigDecimal imprestLimit) {}

    public record CashBookResponse(
            UUID id, UUID branchId, String code, String name, String bookType,
            UUID glAccountId, BigDecimal imprestLimit, boolean active, BigDecimal balance) {
        public static CashBookResponse of(CashBook b, BigDecimal balance) {
            return new CashBookResponse(b.getId(), b.getBranchId(), b.getCode(), b.getName(),
                    b.getBookType(), b.getGlAccountId(), b.getImprestLimit(), b.isActive(), balance);
        }
    }

    // ---- Cash movement ----
    public record CashMovementRequest(
            @NotNull UUID cashBookId,
            @NotBlank String txnType,            // SALE, PAYOUT, DEPOSIT_TO_BANK, TRANSFER_OUT, PETTY_EXPENSE, PETTY_TOPUP, OPENING_FLOAT, ADJUSTMENT
            @NotNull @PositiveOrZero BigDecimal amount,
            LocalDate txnDate,
            UUID counterCashBookId,              // for transfers
            UUID bankAccountId,                  // for deposit-to-bank
            UUID contraAccountId,                // expense/income side
            UUID tillSessionId,
            String referenceNo,
            String billPhotoUrl,
            String narration) {}

    public record CashTxnResponse(
            UUID id, UUID cashBookId, UUID branchId, LocalDate txnDate, String txnType,
            String direction, BigDecimal amount, UUID counterCashBookId, UUID bankAccountId,
            UUID contraAccountId, UUID tillSessionId, String referenceNo, String narration,
            UUID journalId, String status) {
        public static CashTxnResponse of(CashTxn t) {
            return new CashTxnResponse(t.getId(), t.getCashBookId(), t.getBranchId(), t.getTxnDate(),
                    t.getTxnType(), t.getDirection(), t.getAmount(), t.getCounterCashBookId(),
                    t.getBankAccountId(), t.getContraAccountId(), t.getTillSessionId(),
                    t.getReferenceNo(), t.getNarration(), t.getJournalId(), t.getStatus());
        }
    }

    // ---- Till session ----
    public record OpenTillRequest(
            @NotNull UUID branchId,
            @NotNull UUID cashBookId,
            String terminalCode,
            UUID cashierId,
            @NotNull @PositiveOrZero BigDecimal openingFloat) {}

    public record DenomLine(@NotNull BigDecimal denom, int qty) {}

    public record CloseTillRequest(
            BigDecimal countedCash,              // either countedCash OR denominations
            List<DenomLine> denominations,
            String notes) {}

    public record ApproveTillRequest(boolean approve, String notes) {}

    public record TillSessionResponse(
            UUID id, UUID branchId, UUID cashBookId, String terminalCode, UUID cashierId,
            Instant openedAt, BigDecimal openingFloat, BigDecimal expectedCash, BigDecimal countedCash,
            BigDecimal shortExcess, String status, UUID supervisorId, Instant approvedAt, String notes,
            List<DenomLine> denominations) {
        public static TillSessionResponse of(TillSession s, List<TillDenomination> denoms) {
            List<DenomLine> lines = denoms.stream()
                    .map(d -> new DenomLine(d.getDenom(), d.getQty())).toList();
            return new TillSessionResponse(s.getId(), s.getBranchId(), s.getCashBookId(),
                    s.getTerminalCode(), s.getCashierId(), s.getOpenedAt(), s.getOpeningFloat(),
                    s.getExpectedCash(), s.getCountedCash(), s.getShortExcess(), s.getStatus(),
                    s.getSupervisorId(), s.getApprovedAt(), s.getNotes(), lines);
        }
    }

    // ---- Daily cash book ----
    public record LockDayRequest(@NotNull UUID cashBookId, @NotNull LocalDate bookDate) {}

    public record CashDayResponse(
            UUID id, UUID cashBookId, LocalDate bookDate, BigDecimal openingBalance,
            BigDecimal closingBalance, String status, List<CashTxnResponse> txns) {}
}
