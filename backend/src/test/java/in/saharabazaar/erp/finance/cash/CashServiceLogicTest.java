package in.saharabazaar.erp.finance.cash;

import in.saharabazaar.erp.finance.cash.CashDtos.CloseTillRequest;
import in.saharabazaar.erp.finance.cash.CashDtos.DenomLine;
import in.saharabazaar.erp.finance.dto.FinanceDtos.CreateJournalRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Finance F2 · Module 8 (Cash Management) core logic:
 * movement direction, denomination counting, expected/short-excess, and GL line orientation.
 * Pure (no Spring, no DB) — the DB-backed idempotency/period-lock path is covered separately.
 */
class CashServiceLogicTest {

    // ---- direction mapping ----
    @Test
    void directionForMapsInAndOutTypes() {
        assertEquals("IN", CashService.directionFor("SALE"));
        assertEquals("IN", CashService.directionFor("TRANSFER_IN"));
        assertEquals("IN", CashService.directionFor("PETTY_TOPUP"));
        assertEquals("IN", CashService.directionFor("OPENING_FLOAT"));
        assertEquals("OUT", CashService.directionFor("PAYOUT"));
        assertEquals("OUT", CashService.directionFor("DEPOSIT_TO_BANK"));
        assertEquals("OUT", CashService.directionFor("TRANSFER_OUT"));
        assertEquals("OUT", CashService.directionFor("PETTY_EXPENSE"));
        assertEquals("IN", CashService.directionFor("ADJUSTMENT"));
    }

    @Test
    void directionForRejectsUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> CashService.directionFor("WHATEVER"));
    }

    // ---- denomination counting ----
    @Test
    void countedFromSumsDenominations() {
        CloseTillRequest req = new CloseTillRequest(null, List.of(
                new DenomLine(new BigDecimal("500"), 2),   // 1000
                new DenomLine(new BigDecimal("100"), 3),   //  300
                new DenomLine(new BigDecimal("10"), 5)), "ok");   // 50
        assertEquals(0, new BigDecimal("1350").compareTo(CashService.countedFrom(req)));
    }

    @Test
    void countedFromFallsBackToCountedCash() {
        CloseTillRequest req = new CloseTillRequest(new BigDecimal("4200.00"), null, null);
        assertEquals(0, new BigDecimal("4200.00").compareTo(CashService.countedFrom(req)));
    }

    @Test
    void countedFromRequiresCountOrDenoms() {
        CloseTillRequest req = new CloseTillRequest(null, null, null);
        assertThrows(IllegalArgumentException.class, () -> CashService.countedFrom(req));
    }

    // ---- expected cash & short/excess ----
    @Test
    void expectedIsOpeningFloatPlusNet() {
        BigDecimal expected = CashService.expected(new BigDecimal("2000"), new BigDecimal("5000"));
        assertEquals(0, new BigDecimal("7000").compareTo(expected));
    }

    @Test
    void shortWhenCountedBelowExpected() {
        BigDecimal expected = CashService.expected(new BigDecimal("2000"), new BigDecimal("5000")); // 7000
        BigDecimal shortExcess = new BigDecimal("6950").subtract(expected);
        assertEquals(-1, shortExcess.signum());                       // short
        assertEquals(0, new BigDecimal("-50").compareTo(shortExcess));
    }

    @Test
    void excessWhenCountedAboveExpected() {
        BigDecimal expected = CashService.expected(new BigDecimal("2000"), new BigDecimal("5000")); // 7000
        BigDecimal shortExcess = new BigDecimal("7020").subtract(expected);
        assertEquals(1, shortExcess.signum());                        // excess
        assertEquals(0, new BigDecimal("20").compareTo(shortExcess));
    }

    // ---- GL line orientation ----
    @Test
    void glLineDebitSetsDebitOnly() {
        UUID acct = UUID.randomUUID();
        CreateJournalRequest.Line dr = CashService.glLine(acct, new BigDecimal("100"), true);
        assertEquals(acct, dr.accountId());
        assertEquals(0, new BigDecimal("100").compareTo(dr.debit()));
        assertNull(dr.credit());
    }

    @Test
    void glLineCreditSetsCreditOnly() {
        UUID acct = UUID.randomUUID();
        CreateJournalRequest.Line cr = CashService.glLine(acct, new BigDecimal("100"), false);
        assertEquals(acct, cr.accountId());
        assertEquals(0, new BigDecimal("100").compareTo(cr.credit()));
        assertNull(cr.debit());
    }
}
