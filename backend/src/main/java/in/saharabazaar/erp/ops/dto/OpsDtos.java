package in.saharabazaar.erp.ops.dto;

import in.saharabazaar.erp.ops.FloorTask;
import in.saharabazaar.erp.ops.Wastage;
import in.saharabazaar.erp.ops.WastageLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class OpsDtos {
    private OpsDtos() {}

    // ---- Floor tasks ----
    public record CreateTaskRequest(
            @NotNull UUID storeId,
            @NotBlank String taskType,
            @NotBlank String title,
            String detail,
            UUID productId,
            UUID locationId,
            String priority,
            boolean requiresEvidence,
            UUID assignedTo
    ) {}

    public record TaskResponse(UUID id, String taskType, String title, String priority,
                               UUID assignedTo, String status, Integer version) {
        public static TaskResponse from(FloorTask t) {
            return new TaskResponse(t.getId(), t.getTaskType(), t.getTitle(), t.getPriority(),
                    t.getAssignedTo(), t.getStatus(), t.getVersion());
        }
    }

    // ---- Wastage ----
    public record CreateWastageRequest(
            UUID storeId,
            UUID warehouseId,
            @NotBlank String lossClass,
            @NotEmpty @Valid List<Line> lines
    ) {
        public record Line(
                @NotNull UUID productId,
                UUID locationId,
                String batchNo,
                @NotNull @Positive BigDecimal qty,
                BigDecimal unitCost,
                @NotBlank String reasonCode,
                String evidenceUrl
        ) {}
    }

    public record WastageResponse(UUID id, String documentNo, String lossClass, String status,
                                  List<LineResponse> lines) {
        public record LineResponse(UUID productId, BigDecimal qty, String reasonCode, BigDecimal unitCost) {}

        public static WastageResponse from(Wastage w) {
            List<LineResponse> lines = w.getLines().stream().map(WastageResponse::line).toList();
            return new WastageResponse(w.getId(), w.getDocumentNo(), w.getLossClass(), w.getStatus(), lines);
        }
        private static LineResponse line(WastageLine l) {
            return new LineResponse(l.getProductId(), l.getQty(), l.getReasonCode(), l.getUnitCost());
        }
    }
}
