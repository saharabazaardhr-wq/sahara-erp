package in.saharabazaar.erp.hr;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.hr.dto.HrDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** HR API — employees + attendance (Blueprint §4.15). Restricted to HR roles. */
@RestController
@RequestMapping("/api/v1")
public class HrController {

    private final HrService service;

    public HrController(HrService service) {
        this.service = service;
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<EmployeeResponse> listEmployees(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Employee> result = service.listEmployees(JwtClaims.companyId(jwt), q,
                PageRequest.of(page, size, Sort.by("fullName")));
        return PageResponse.of(result, EmployeeResponse::from);
    }

    @PostMapping("/employees")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<EmployeeResponse> createEmployee(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateEmployeeRequest request) {
        Employee e = service.createEmployee(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/employees/" + e.getId()))
                .body(EmployeeResponse.from(e));
    }

    @GetMapping("/employees/{id}")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public EmployeeDetailResponse getEmployee(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return EmployeeDetailResponse.from(service.getEmployee(JwtClaims.companyId(jwt), id));
    }

    @GetMapping("/employees/{id}/documents")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public List<DocumentResponse> listDocuments(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.listDocuments(JwtClaims.companyId(jwt), id)
                .stream().map(DocumentResponse::from).toList();
    }

    @PostMapping("/employees/{id}/documents")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<DocumentResponse> addDocument(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody CreateDocumentRequest request) {
        EmployeeDocument d = service.addDocument(JwtClaims.companyId(jwt), id, request);
        return ResponseEntity.created(URI.create("/api/v1/employees/" + id + "/documents/" + d.getId()))
                .body(DocumentResponse.from(d));
    }

    @PostMapping("/documents/{id}/verify")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public DocumentResponse verifyDocument(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return DocumentResponse.from(service.verifyDocument(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }

    /** Employee-level KYC approval. Body: {"status":"VERIFIED"} (or REJECTED/PENDING). */
    @PostMapping("/employees/{id}/verify-kyc")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public EmployeeResponse verifyKyc(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                      @RequestBody(required = false) Map<String, String> body) {
        String status = body != null ? body.get("status") : null;
        return EmployeeResponse.from(service.verifyKyc(JwtClaims.companyId(jwt), id, status, JwtClaims.actorId(jwt)));
    }

    @PostMapping("/attendance/check-in")
    @PreAuthorize("hasAuthority('SCOPE_hr.attendance')")
    public AttendanceResponse checkIn(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AttendanceRequest req) {
        return AttendanceResponse.from(service.checkIn(JwtClaims.companyId(jwt), req));
    }

    @PostMapping("/attendance/check-out")
    @PreAuthorize("hasAuthority('SCOPE_hr.attendance')")
    public AttendanceResponse checkOut(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AttendanceRequest req) {
        return AttendanceResponse.from(service.checkOut(JwtClaims.companyId(jwt), req));
    }
}
