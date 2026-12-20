package in.saharabazaar.erp.compliance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

/** Phase 5 DTOs — Disciplinary, Grievance, POSH, Compliance (Blueprint #16–18, #25–26). */
public final class ComplianceDtos {
    private ComplianceDtos() {}

    // Disciplinary
    public record CreateDisciplinaryRequest(@NotNull UUID employeeId, @NotBlank String incidentType,
                                            String description, String actionTaken, LocalDate openedAt) {}
    public record DisciplinaryRow(UUID id, UUID employeeId, String incidentType, String description,
                                  String actionTaken, String status, LocalDate openedAt, LocalDate closedAt) {
        public static DisciplinaryRow from(DisciplinaryCase d) {
            return new DisciplinaryRow(d.getId(), d.getEmployeeId(), d.getIncidentType(), d.getDescription(),
                    d.getActionTaken(), d.getStatus(), d.getOpenedAt(), d.getClosedAt());
        }
    }

    // Grievance
    public record CreateGrievanceRequest(UUID employeeId, @NotBlank String category, String description, Boolean confidential) {}
    public record ResolveGrievanceRequest(@NotBlank String status, String resolution) {}
    public record GrievanceRow(UUID id, UUID employeeId, String category, String description,
                               boolean confidential, String status, String resolution) {
        public static GrievanceRow from(Grievance g) {
            return new GrievanceRow(g.getId(), g.getEmployeeId(), g.getCategory(), g.getDescription(),
                    g.isConfidential(), g.getStatus(), g.getResolution());
        }
    }

    // POSH (confidential)
    public record CreatePoshRequest(@NotBlank String complaintNo, String summary, LocalDate reportedAt) {}
    public record PoshRow(UUID id, String complaintNo, String summary, String status, LocalDate reportedAt) {
        public static PoshRow from(PoshCase p) {
            return new PoshRow(p.getId(), p.getComplaintNo(), p.getSummary(), p.getStatus(), p.getReportedAt());
        }
    }

    // Compliance obligation
    public record CreateObligationRequest(@NotBlank String lawName, @NotBlank String activity, String frequency,
                                          LocalDate dueDate, String responsible) {}
    public record ObligationRow(UUID id, String lawName, String activity, String frequency, LocalDate dueDate,
                                String responsible, String status) {
        public static ObligationRow from(ComplianceObligation o) {
            return new ObligationRow(o.getId(), o.getLawName(), o.getActivity(), o.getFrequency(), o.getDueDate(),
                    o.getResponsible(), o.getStatus());
        }
    }
}
