package in.saharabazaar.erp.common;

import java.time.Instant;
import java.util.List;

/**
 * Consistent error envelope for the whole API (Blueprint §9).
 * Includes a requestId for correlation with audit/log records.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        String requestId,
        List<FieldError> fieldErrors
) {
    public record FieldError(String field, String message) {}
}
