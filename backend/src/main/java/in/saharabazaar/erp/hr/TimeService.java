package in.saharabazaar.erp.hr;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.hr.dto.TimeDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/** Attendance, roster, leave and overtime (Blueprint §5–7, §10). */
@Service
public class TimeService {

    private final AttendanceRepository attendance;
    private final ShiftRosterRepository rosters;
    private final LeaveApplicationRepository leaves;
    private final LeaveBalanceRepository balances;
    private final OvertimeRepository overtimes;

    public TimeService(AttendanceRepository attendance, ShiftRosterRepository rosters,
                       LeaveApplicationRepository leaves, LeaveBalanceRepository balances,
                       OvertimeRepository overtimes) {
        this.attendance = attendance;
        this.rosters = rosters;
        this.leaves = leaves;
        this.balances = balances;
        this.overtimes = overtimes;
    }

    // ---- Attendance ----
    @Transactional(readOnly = true)
    public Page<Attendance> listAttendance(UUID companyId, LocalDate date, Pageable p) {
        return date != null ? attendance.findByCompanyIdAndBusinessDate(companyId, date, p)
                : attendance.findByCompanyId(companyId, p);
    }

    @Transactional(readOnly = true)
    public java.util.List<Attendance> listAttendanceRange(UUID companyId, LocalDate from, LocalDate to) {
        return attendance.findByCompanyIdAndBusinessDateBetweenOrderByBusinessDateAsc(companyId, from, to);
    }

    @Transactional
    public Attendance mark(UUID companyId, UUID actorId, MarkAttendanceRequest req) {
        LocalDate date = req.businessDate() != null ? req.businessDate() : LocalDate.now();
        Attendance a = attendance.findByCompanyIdAndEmployeeIdAndBusinessDate(companyId, req.employeeId(), date)
                .orElseGet(() -> {
                    Attendance x = new Attendance();
                    x.setCompanyId(companyId);
                    x.setEmployeeId(req.employeeId());
                    x.setBusinessDate(date);
                    return x;
                });
        if (req.status() != null) a.setStatus(req.status());
        a.setSource(req.source() != null ? req.source() : "MANUAL");
        if (req.lateMinutes() != null) a.setLateMinutes(req.lateMinutes());
        if (req.reason() != null) a.setCorrectionReason(req.reason());
        if (req.checkIn() != null) a.setCheckIn(req.checkIn());
        if (req.checkOut() != null) a.setCheckOut(req.checkOut());
        if (req.latitude() != null) a.setLatitude(req.latitude());
        if (req.longitude() != null) a.setLongitude(req.longitude());
        if (req.geoAddress() != null) a.setGeoAddress(req.geoAddress());
        a.setCorrectedBy(actorId);
        return attendance.save(a);
    }

    // ---- Roster ----
    @Transactional(readOnly = true)
    public Page<ShiftRoster> listRoster(UUID companyId, Pageable p) {
        return rosters.findByCompanyId(companyId, p);
    }

    @Transactional
    public ShiftRoster createRoster(UUID companyId, CreateRosterRequest req) {
        ShiftRoster r = new ShiftRoster();
        r.setCompanyId(companyId);
        r.setEmployeeId(req.employeeId());
        r.setRosterDate(req.rosterDate());
        r.setShiftStart(req.shiftStart());
        r.setShiftEnd(req.shiftEnd());
        r.setStoreId(req.storeId());
        r.setStatus("PUBLISHED");
        return rosters.save(r);
    }

    // ---- Leave ----
    @Transactional(readOnly = true)
    public Page<LeaveApplication> listLeaves(UUID companyId, Pageable p) {
        return leaves.findByCompanyId(companyId, p);
    }

    @Transactional
    public LeaveApplication applyLeave(UUID companyId, ApplyLeaveRequest req) {
        if (req.toDate().isBefore(req.fromDate())) {
            throw new IllegalArgumentException("To date cannot be before from date");
        }
        long days = ChronoUnit.DAYS.between(req.fromDate(), req.toDate()) + 1;
        LeaveApplication l = new LeaveApplication();
        l.setCompanyId(companyId);
        l.setEmployeeId(req.employeeId());
        l.setLeaveType(req.leaveType());
        l.setFromDate(req.fromDate());
        l.setToDate(req.toDate());
        l.setDays(BigDecimal.valueOf(days));
        l.setReason(req.reason());
        l.setStatus("REQUESTED");
        return leaves.save(l);
    }

    @Transactional
    public LeaveApplication decideLeave(UUID companyId, UUID id, UUID actorId, String status) {
        LeaveApplication l = leaves.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Leave not found: " + id));
        l.setStatus(status);
        l.setApprovedBy(actorId);
        if ("APPROVED".equals(status)) {
            int year = l.getFromDate().getYear();
            LeaveBalance bal = balances
                    .findByCompanyIdAndEmployeeIdAndLeaveTypeAndYear(companyId, l.getEmployeeId(), l.getLeaveType(), year)
                    .orElseGet(() -> {
                        LeaveBalance b = new LeaveBalance();
                        b.setCompanyId(companyId);
                        b.setEmployeeId(l.getEmployeeId());
                        b.setLeaveType(l.getLeaveType());
                        b.setYear(year);
                        b.setEntitled(BigDecimal.ZERO);
                        b.setUsed(BigDecimal.ZERO);
                        return b;
                    });
            bal.setUsed(bal.getUsed().add(l.getDays()));
            balances.save(bal);
        }
        return leaves.save(l);
    }

    @Transactional(readOnly = true)
    public List<LeaveBalance> leaveBalances(UUID companyId, UUID employeeId) {
        return balances.findByCompanyIdAndEmployeeId(companyId, employeeId);
    }

    // ---- Overtime ----
    @Transactional(readOnly = true)
    public Page<Overtime> listOvertime(UUID companyId, Pageable p) {
        return overtimes.findByCompanyId(companyId, p);
    }

    @Transactional
    public Overtime requestOvertime(UUID companyId, RequestOvertimeRequest req) {
        Overtime o = new Overtime();
        o.setCompanyId(companyId);
        o.setEmployeeId(req.employeeId());
        o.setBusinessDate(req.businessDate());
        o.setHours(req.hours());
        o.setStatus("REQUESTED");
        return overtimes.save(o);
    }

    @Transactional
    public Overtime decideOvertime(UUID companyId, UUID id, UUID actorId, String status) {
        Overtime o = overtimes.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Overtime not found: " + id));
        o.setStatus(status);
        o.setApprovedBy(actorId);
        return overtimes.save(o);
    }
}
