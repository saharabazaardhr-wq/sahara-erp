package in.saharabazaar.erp.hr;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.hr.dto.TimeDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Phase 2 API — Attendance, Roster, Leave, Overtime (Blueprint §5–7, §10). */
@RestController
@RequestMapping("/api/v1")
public class TimeController {

    private final TimeService service;

    public TimeController(TimeService service) {
        this.service = service;
    }

    private PageRequest page(int page, int size, String sortBy) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, sortBy));
    }

    // ---- Attendance ----
    @GetMapping("/attendance")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<AttendanceRow> listAttendance(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(service.listAttendance(JwtClaims.companyId(jwt), date, page(page, size, "businessDate")),
                AttendanceRow::from);
    }

    @PostMapping("/attendance/mark")
    @PreAuthorize("hasAuthority('SCOPE_hr.attendance')")
    public AttendanceRow mark(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MarkAttendanceRequest req) {
        return AttendanceRow.from(service.mark(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req));
    }

    /** Monthly attendance sheet source: all attendance between two dates. */
    @GetMapping("/attendance/range")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public java.util.List<AttendanceRow> attendanceRange(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.listAttendanceRange(JwtClaims.companyId(jwt), from, to)
                .stream().map(AttendanceRow::from).toList();
    }

    // ---- Roster ----
    @GetMapping("/roster")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<RosterRow> listRoster(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(service.listRoster(JwtClaims.companyId(jwt), page(page, size, "rosterDate")),
                RosterRow::from);
    }

    @PostMapping("/roster")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<RosterRow> createRoster(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateRosterRequest req) {
        ShiftRoster r = service.createRoster(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/roster/" + r.getId())).body(RosterRow.from(r));
    }

    // ---- Leave ----
    @GetMapping("/leaves")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<LeaveRow> listLeaves(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listLeaves(JwtClaims.companyId(jwt), page(page, size, "fromDate")),
                LeaveRow::from);
    }

    @PostMapping("/leaves")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<LeaveRow> applyLeave(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ApplyLeaveRequest req) {
        LeaveApplication l = service.applyLeave(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/leaves/" + l.getId())).body(LeaveRow.from(l));
    }

    @PostMapping("/leaves/{id}/decide")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public LeaveRow decideLeave(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return LeaveRow.from(service.decideLeave(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), status));
    }

    @GetMapping("/employees/{id}/leave-balance")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public List<LeaveBalanceRow> leaveBalance(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.leaveBalances(JwtClaims.companyId(jwt), id).stream().map(LeaveBalanceRow::from).toList();
    }

    // ---- Overtime ----
    @GetMapping("/overtime")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<OvertimeRow> listOvertime(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listOvertime(JwtClaims.companyId(jwt), page(page, size, "businessDate")),
                OvertimeRow::from);
    }

    @PostMapping("/overtime")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<OvertimeRow> requestOvertime(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RequestOvertimeRequest req) {
        Overtime o = service.requestOvertime(JwtClaims.companyId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/overtime/" + o.getId())).body(OvertimeRow.from(o));
    }

    @PostMapping("/overtime/{id}/decide")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public OvertimeRow decideOvertime(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return OvertimeRow.from(service.decideOvertime(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), status));
    }
}
