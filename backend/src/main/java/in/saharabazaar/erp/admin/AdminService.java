package in.saharabazaar.erp.admin;

import in.saharabazaar.erp.admin.AdminDtos.CreateCompanyRequest;
import in.saharabazaar.erp.admin.AdminDtos.CreateUserRequest;
import in.saharabazaar.erp.auth.AppLogin;
import in.saharabazaar.erp.auth.AppLoginRepository;
import in.saharabazaar.erp.common.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** User/role management, companies (multi-entity), audit log (Blueprint §26, §29, §31). */
@Service
public class AdminService {

    private final AppLoginRepository logins;
    private final AppUserRepository appUsers;
    private final CompanyRepository companies;
    private final AuditLogRepository audits;
    private final AuditService auditService;
    private final PasswordEncoder encoder;

    public AdminService(AppLoginRepository logins, AppUserRepository appUsers, CompanyRepository companies,
                        AuditLogRepository audits, AuditService auditService, PasswordEncoder encoder) {
        this.logins = logins;
        this.appUsers = appUsers;
        this.companies = companies;
        this.audits = audits;
        this.auditService = auditService;
        this.encoder = encoder;
    }

    /** Best-effort audit: runs in its own transaction and never breaks the caller. */
    public void log(UUID companyId, UUID actorId, String action, String objectType, String objectId, String reason) {
        try {
            auditService.record(companyId, actorId, action, objectType, objectId, reason);
        } catch (Exception ignored) {
            // audit logging must never fail the business operation
        }
    }

    // ---- Users & roles ----
    @Transactional(readOnly = true)
    public List<AppLogin> listUsers(UUID companyId) {
        return logins.findByCompanyId(companyId);
    }

    @Transactional
    public AppLogin createUser(UUID companyId, UUID actorId, CreateUserRequest req) {
        if (logins.existsByUsernameIgnoreCase(req.username())) {
            throw new IllegalArgumentException("Username already exists: " + req.username());
        }
        UUID targetCompany = req.companyId() != null ? req.companyId() : companyId;
        UUID id = UUID.randomUUID();

        AppLogin u = new AppLogin();
        u.setId(id);
        u.setCompanyId(targetCompany);
        u.setUsername(req.username());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setFullName(req.fullName());
        u.setScopes(Roles.scopesFor(req.role()));
        u.setActive(true);
        logins.save(u);

        // mirror into core.app_user so audit FKs resolve for this user's actions
        AppUser mirror = new AppUser();
        mirror.setId(id);
        mirror.setCompanyId(targetCompany);
        mirror.setUsername(req.username());
        mirror.setFullName(req.fullName() != null ? req.fullName() : req.username());
        appUsers.save(mirror);

        log(targetCompany, actorId, "CREATE", "core.app_login", id.toString(), "role=" + req.role());
        return u;
    }

    @Transactional
    public AppLogin setActive(UUID companyId, UUID id, UUID actorId, boolean active) {
        AppLogin u = logins.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
        u.setActive(active);
        logins.save(u);
        log(companyId, actorId, active ? "ENABLE" : "DISABLE", "core.app_login", id.toString(), null);
        return u;
    }

    // ---- Companies (multi-entity) ----
    @Transactional(readOnly = true)
    public List<Company> listCompanies() {
        return companies.findAll();
    }

    @Transactional
    public Company createCompany(UUID actorId, UUID actorCompany, CreateCompanyRequest req) {
        if (companies.existsByCode(req.code())) {
            throw new IllegalArgumentException("Company code already exists: " + req.code());
        }
        Company c = new Company();
        c.setCode(req.code());
        c.setLegalName(req.legalName());
        c.setTradeName(req.tradeName());
        c.setGstin(req.gstin());
        c.setPan(req.pan());
        c.setCreatedBy(actorId);
        c.setUpdatedBy(actorId);
        companies.save(c);
        log(actorCompany, actorId, "CREATE", "core.company", c.getId().toString(), "code=" + req.code());
        return c;
    }

    // ---- Audit ----
    @Transactional(readOnly = true)
    public Page<AuditLog> listAudit(UUID companyId, Pageable p) {
        return audits.findByCompanyId(companyId, p);
    }
}
