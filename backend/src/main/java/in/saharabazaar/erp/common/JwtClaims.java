package in.saharabazaar.erp.common;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/** Extracts tenant/actor identity from the OAuth2 access token (Blueprint §3, §9). */
public final class JwtClaims {
    private JwtClaims() {}

    public static UUID companyId(Jwt jwt) {
        String c = jwt.getClaimAsString("company_id");
        if (c == null) throw new IllegalArgumentException("Token missing company_id claim");
        return UUID.fromString(c);
    }

    public static UUID actorId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
