package in.saharabazaar.erp.admin;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Mirror into core.app_user so audit FKs (created_by/approved_by/verified_by) resolve
 *  for password-based logins. status/version/created_at use DB defaults. */
@Entity
@Table(schema = "core", name = "app_user")
@Getter
@Setter
public class AppUser {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "username", nullable = false) private String username;
    @Column(name = "full_name", nullable = false) private String fullName;
}
