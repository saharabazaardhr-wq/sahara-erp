package in.saharabazaar.erp.admin;

import in.saharabazaar.erp.auth.AppLogin;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

/** Phase 8 DTOs — users/roles, companies, audit (Blueprint §26, §29, §31). */
public final class AdminDtos {
    private AdminDtos() {}

    public record CreateUserRequest(@NotBlank String username, @NotBlank String password,
                                    String fullName, @NotBlank String role, UUID companyId) {}

    public record UserRow(UUID id, String username, String fullName, String scopes, boolean active) {
        public static UserRow from(AppLogin u) {
            return new UserRow(u.getId(), u.getUsername(), u.getFullName(), u.getScopes(), u.isActive());
        }
    }

    public record CreateCompanyRequest(@NotBlank String code, @NotBlank String legalName,
                                       String tradeName, String gstin, String pan) {}

    public record CompanyRow(UUID id, String code, String legalName, String tradeName) {
        public static CompanyRow from(Company c) {
            return new CompanyRow(c.getId(), c.getCode(), c.getLegalName(), c.getTradeName());
        }
    }

    public record AuditRow(Long id, UUID actorUserId, String action, String objectType, String objectId, Instant createdAt) {
        public static AuditRow from(AuditLog a) {
            return new AuditRow(a.getId(), a.getActorUserId(), a.getAction(), a.getObjectType(), a.getObjectId(), a.getCreatedAt());
        }
    }
}
