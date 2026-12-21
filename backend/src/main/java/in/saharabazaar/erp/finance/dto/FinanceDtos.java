package in.saharabazaar.erp.finance.dto;

import in.saharabazaar.erp.finance.Account;
import in.saharabazaar.erp.finance.Journal;
import in.saharabazaar.erp.finance.JournalLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class FinanceDtos {
    private FinanceDtos() {}

    // ---- Accounts ----
    public record CreateAccountRequest(
            @NotBlank String code,
            @NotBlank String name,
            @NotBlank String accountType,
            UUID parentId,
            Boolean postable,
            String currency
    ) {}

    public record AccountResponse(UUID id, String code, String name, String accountType,
                                  UUID parentId, boolean postable, String currency, Integer version) {
        public static AccountResponse from(Account a) {
            return new AccountResponse(a.getId(), a.getCode(), a.getName(), a.getAccountType(),
                    a.getParentId(), a.isPostable(), a.getCurrency(), a.getVersion());
        }
    }

    // ---- Journals ----
    public record CreateJournalRequest(
            @NotBlank String voucherType,
            LocalDate documentDate,
            LocalDate postingDate,
            UUID periodId,
            String narration,
            String sourceType,
            UUID sourceId,
            @NotEmpty @Valid List<Line> lines
    ) {
        public record Line(
                @NotNull UUID accountId,
                UUID costCenterId,
                BigDecimal debit,
                BigDecimal credit,
                String subledger,
                String partyType,
                UUID partyId,
                String narration
        ) {}
    }

    public record JournalResponse(
            UUID id, String documentNo, String voucherType, LocalDate postingDate,
            String status, BigDecimal totalDebit, BigDecimal totalCredit,
            List<LineResponse> lines, Integer version) {

        public record LineResponse(int lineNo, UUID accountId, BigDecimal debit, BigDecimal credit,
                                   String subledger) {}

        public static JournalResponse from(Journal j) {
            BigDecimal dr = j.getLines().stream().map(JournalLine::getDebit)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cr = j.getLines().stream().map(JournalLine::getCredit)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            List<LineResponse> lines = j.getLines().stream()
                    .sorted((a, b) -> Integer.compare(a.getLineNo(), b.getLineNo()))
                    .map(l -> new LineResponse(l.getLineNo(), l.getAccountId(), l.getDebit(),
                            l.getCredit(), l.getSubledger()))
                    .toList();
            return new JournalResponse(j.getId(), j.getDocumentNo(), j.getVoucherType(),
                    j.getPostingDate(), j.getStatus(), dr, cr, lines, j.getVersion());
        }
    }
}
