package in.saharabazaar.erp.hr.dto;

import in.saharabazaar.erp.hr.Attendance;
import in.saharabazaar.erp.hr.LeaveApplication;
import in.saharabazaar.erp.hr.LeaveBalance;
import in.saharabazaar.erp.hr.Overtime;
import in.saharabazaar.erp.hr.ShiftRoster;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Phase 2 — Attendance, Roster, Leave, Overtime (Blueprint §5–7, §10). */
public final class TimeDtos {
    private TimeDtos() {}

    // ---- Attendance (#05) ----
    public record MarkAttendanceRequest(
            @NotNull UUID employeeId, LocalDate businessDate, String status,
            Integer lateMinutes, String reason, String source,
            Instant checkIn, Instant checkOut,
            java.math.BigDecimal latitude, java.math.BigDecimal longitude, String geoAddress) {}

    public record AttendanceRow(UUID id, UUID employeeId, LocalDate businessDate, Instant checkIn,
                                Instant checkOut, String status, Integer lateMinutes, String source,
                                java.math.BigDecimal latitude, java.math.BigDecimal longitude, String geoAddress) {
        public static AttendanceRow from(Attendance a) {
            return new AttendanceRow(a.getId(), a.getEmployeeId(), a.getBusinessDate(), a.getCheckIn(),
                    a.getCheckOut(), a.getStatus(), a.getLateMinutes(), a.getSource(),
                    a.getLatitude(), a.getLongitude(), a.getGeoAddress());
        }
    }

    // ---- Roster (#06) ----
    public record CreateRosterRequest(
            @NotNull UUID employeeId, @NotNull LocalDate rosterDate,
            LocalTime shiftStart, LocalTime shiftEnd, UUID storeId) {}

    public record RosterRow(UUID id, UUID employeeId, LocalDate rosterDate, LocalTime shiftStart,
                            LocalTime shiftEnd, String status) {
        public static RosterRow from(ShiftRoster r) {
            return new RosterRow(r.getId(), r.getEmployeeId(), r.getRosterDate(), r.getShiftStart(),
                    r.getShiftEnd(), r.getStatus());
        }
    }

    // ---- Leave (#07) ----
    public record ApplyLeaveRequest(
            @NotNull UUID employeeId, @NotBlank String leaveType,
            @NotNull LocalDate fromDate, @NotNull LocalDate toDate, String reason) {}

    public record LeaveRow(UUID id, UUID employeeId, String leaveType, LocalDate fromDate, LocalDate toDate,
                           BigDecimal days, String reason, String status) {
        public static LeaveRow from(LeaveApplication l) {
            return new LeaveRow(l.getId(), l.getEmployeeId(), l.getLeaveType(), l.getFromDate(), l.getToDate(),
                    l.getDays(), l.getReason(), l.getStatus());
        }
    }

    public record LeaveBalanceRow(String leaveType, Integer year, BigDecimal entitled, BigDecimal used) {
        public static LeaveBalanceRow from(LeaveBalance b) {
            return new LeaveBalanceRow(b.getLeaveType(), b.getYear(), b.getEntitled(), b.getUsed());
        }
    }

    // ---- Overtime (#10) ----
    public record RequestOvertimeRequest(
            @NotNull UUID employeeId, @NotNull LocalDate businessDate, @NotNull BigDecimal hours) {}

    public record OvertimeRow(UUID id, UUID employeeId, LocalDate businessDate, BigDecimal hours, String status) {
        public static OvertimeRow from(Overtime o) {
            return new OvertimeRow(o.getId(), o.getEmployeeId(), o.getBusinessDate(), o.getHours(), o.getStatus());
        }
    }
}
