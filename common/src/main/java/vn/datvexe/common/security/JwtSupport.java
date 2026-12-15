package vn.datvexe.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/**
 * Phat hanh (user-service) va xac thuc (api-gateway, realtime-service) JWT HS256.
 * Nang cap len RS256/Keycloak: chi can thay lop nay, cac service khac khong doi vi chi doc header.
 */
public class JwtSupport {

    public record Principal(long userId, String email, List<String> roles, Long operatorId) {
        public boolean hasRole(String role) { return roles.contains(role); }
    }

    private final SecretKey key;
    private final Duration ttl;

    public JwtSupport(String secret, Duration ttl) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("JWT secret phai dai it nhat 32 ky tu");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttl = ttl;
    }

    public String issue(Principal p) {
        Instant now = Instant.now();
        var b = Jwts.builder()
                .subject(String.valueOf(p.userId()))
                .claim("email", p.email())
                .claim("roles", p.roles())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)));
        if (p.operatorId() != null) b.claim("operatorId", p.operatorId());
        return b.signWith(key).compact();
    }

    /** Nem exception (JwtException) neu token sai chu ky / het han. */
    @SuppressWarnings("unchecked")
    public Principal verify(String token) {
        Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        Number op = c.get("operatorId", Number.class);
        return new Principal(Long.parseLong(c.getSubject()), c.get("email", String.class),
                (List<String>) c.get("roles", List.class), op == null ? null : op.longValue());
    }

    public Duration ttl() { return ttl; }
}
