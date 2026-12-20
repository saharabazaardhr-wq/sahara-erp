package in.saharabazaar.erp.people;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Phase 4 DTOs — Performance, Tasks, Training, Communication (Blueprint #13–15, #21). */
public final class PeopleDtos {
    private PeopleDtos() {}

    // KPI
    public record CreateKpiRequest(@NotNull UUID employeeId, @NotBlank String periodCode, String kpiArea,
                                   BigDecimal score, String rating, String remarks) {}

    public record KpiRow(UUID id, UUID employeeId, String periodCode, String kpiArea, BigDecimal score,
                         String rating, String remarks, String status) {
        public static KpiRow from(KpiReview k) {
            return new KpiRow(k.getId(), k.getEmployeeId(), k.getPeriodCode(), k.getKpiArea(), k.getScore(),
                    k.getRating(), k.getRemarks(), k.getStatus());
        }
    }

    // Task
    public record CreateTaskRequest(@NotBlank String title, String detail, String taskType,
                                    UUID assignedTo, LocalDate dueDate, String priority) {}

    public record TaskRow(UUID id, String title, String taskType, UUID assignedTo, LocalDate dueDate,
                          String priority, String status) {
        public static TaskRow from(HrTask t) {
            return new TaskRow(t.getId(), t.getTitle(), t.getTaskType(), t.getAssignedTo(), t.getDueDate(),
                    t.getPriority(), t.getStatus());
        }
    }

    // Training
    public record CreateTrainingRequest(@NotBlank String title, String trainingType, UUID employeeId,
                                        LocalDate assignedDate, LocalDate expiryDate) {}

    public record TrainingRow(UUID id, String title, String trainingType, UUID employeeId, String status,
                              LocalDate assignedDate, LocalDate completedDate, LocalDate expiryDate) {
        public static TrainingRow from(Training t) {
            return new TrainingRow(t.getId(), t.getTitle(), t.getTrainingType(), t.getEmployeeId(), t.getStatus(),
                    t.getAssignedDate(), t.getCompletedDate(), t.getExpiryDate());
        }
    }

    // Communication
    public record CreateCommRequest(@NotBlank String title, String body, String audience) {}

    public record CommRow(UUID id, String title, String body, String audience) {
        public static CommRow from(Communication c) {
            return new CommRow(c.getId(), c.getTitle(), c.getBody(), c.getAudience());
        }
    }
}
