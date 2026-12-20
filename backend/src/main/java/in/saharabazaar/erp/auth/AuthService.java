package in.saharabazaar.erp.auth;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import in.saharabazaar.erp.auth.AuthDtos.LoginRequest;
import in.saharabazaar.erp.auth.AuthDtos.LoginResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/** Issues a signed (HS256) JWT for a valid username/password (Blueprint §9). */
@Service
public class AuthService {

    private final AppLoginRepository logins;
    private final PasswordEncoder encoder;
    private final byte[] secret;
    private final long ttlSeconds;

    public AuthService(AppLoginRepository logins, PasswordEncoder encoder,
                       @Value("${app.jwt.secret}") String secret,
                       @Value("${app.jwt.ttl-seconds:43200}") long ttlSeconds) {
        this.logins = logins;
        this.encoder = encoder;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlSeconds;
    }

    public LoginResponse login(LoginRequest req) {
        AppLogin u = logins.findByUsernameIgnoreCase(req.username())
                .filter(AppLogin::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        if (!encoder.matches(req.password(), u.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        try {
            Instant now = Instant.now();
            Instant exp = now.plusSeconds(ttlSeconds);
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(u.getId().toString())
                    .claim("company_id", u.getCompanyId().toString())
                    .claim("scope", u.getScopes())
                    .claim("name", u.getFullName())
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(exp))
                    .build();
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(new MACSigner(secret));
            return new LoginResponse(jwt.serialize(), "Bearer", ttlSeconds, u.getFullName(), u.getUsername());
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to issue token", e);
        }
    }
}
