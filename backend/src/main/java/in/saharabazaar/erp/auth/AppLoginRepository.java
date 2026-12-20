package in.saharabazaar.erp.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppLoginRepository extends JpaRepository<AppLogin, UUID> {
    Optional<AppLogin> findByUsernameIgnoreCase(String username);
    List<AppLogin> findByCompanyId(UUID companyId);
    boolean existsByUsernameIgnoreCase(String username);
    Optional<AppLogin> findByIdAndCompanyId(UUID id, UUID companyId);
}
