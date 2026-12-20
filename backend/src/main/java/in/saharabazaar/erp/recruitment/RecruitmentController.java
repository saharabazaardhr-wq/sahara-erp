package in.saharabazaar.erp.recruitment;

import in.saharabazaar.erp.common.JwtClaims;
import in.saharabazaar.erp.common.PageResponse;
import in.saharabazaar.erp.recruitment.RecruitmentDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

/** Recruitment + Joining API (Blueprint §4 #03–#04). Uses HR scopes. */
@RestController
@RequestMapping("/api/v1")
public class RecruitmentController {

    private final RecruitmentService service;

    public RecruitmentController(RecruitmentService service) {
        this.service = service;
    }

    private PageRequest page(int page, int size, String sortBy) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, sortBy));
    }

    // ---- Requisitions ----
    @GetMapping("/requisitions")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<RequisitionResponse> listRequisitions(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listRequisitions(JwtClaims.companyId(jwt), page(page, size, "createdAt")),
                RequisitionResponse::from);
    }

    @PostMapping("/requisitions")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<RequisitionResponse> createRequisition(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateRequisitionRequest req) {
        JobRequisition r = service.createRequisition(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/requisitions/" + r.getId())).body(RequisitionResponse.from(r));
    }

    @PostMapping("/requisitions/{id}/approve")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public RequisitionResponse approveRequisition(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return RequisitionResponse.from(service.approveRequisition(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt)));
    }

    // ---- Candidates ----
    @GetMapping("/candidates")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<CandidateResponse> listCandidates(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listCandidates(JwtClaims.companyId(jwt), page(page, size, "createdAt")),
                CandidateResponse::from);
    }

    @PostMapping("/candidates")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<CandidateResponse> createCandidate(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateCandidateRequest req) {
        Candidate c = service.createCandidate(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/candidates/" + c.getId())).body(CandidateResponse.from(c));
    }

    @PostMapping("/candidates/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public CandidateResponse updateCandidateStatus(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody UpdateCandidateStatusRequest req) {
        return CandidateResponse.from(service.updateCandidateStatus(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), req));
    }

    // ---- Offers ----
    @GetMapping("/offers")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<OfferResponse> listOffers(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listOffers(JwtClaims.companyId(jwt), page(page, size, "createdAt")),
                OfferResponse::from);
    }

    @PostMapping("/offers")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<OfferResponse> createOffer(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateOfferRequest req) {
        JobOffer o = service.createOffer(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/offers/" + o.getId())).body(OfferResponse.from(o));
    }

    @PostMapping("/offers/{id}/status")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public OfferResponse updateOfferStatus(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestParam String status) {
        return OfferResponse.from(service.updateOfferStatus(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), status));
    }

    // ---- Joining ----
    @GetMapping("/joinings")
    @PreAuthorize("hasAuthority('SCOPE_hr.read')")
    public PageResponse<JoiningResponse> listJoinings(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(service.listJoinings(JwtClaims.companyId(jwt), page(page, size, "createdAt")),
                JoiningResponse::from);
    }

    @PostMapping("/joinings")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public ResponseEntity<JoiningResponse> createJoining(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateJoiningRequest req) {
        Joining j = service.createJoining(JwtClaims.companyId(jwt), JwtClaims.actorId(jwt), req);
        return ResponseEntity.created(URI.create("/api/v1/joinings/" + j.getId())).body(JoiningResponse.from(j));
    }

    @PostMapping("/joinings/{id}/checklist")
    @PreAuthorize("hasAuthority('SCOPE_hr.write')")
    public JoiningResponse updateChecklist(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody UpdateChecklistRequest req) {
        return JoiningResponse.from(service.updateChecklist(JwtClaims.companyId(jwt), id, JwtClaims.actorId(jwt), req));
    }
}
