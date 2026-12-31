
package nukkaddrop_backend.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationTime;
    private final JwtParser jwtParser;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration:86400000}") long expirationTime) {

        byte[] decodedSecret;

        try {
            decodedSecret = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "JWT secret must be a valid Base64 string", e
            );
        }

        if (decodedSecret.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 bytes for HS256"
            );
        }

        if (expirationTime <= 0) {
            throw new IllegalArgumentException(
                    "JWT expiration time must be greater than zero"
            );
        }

        this.key = Keys.hmacShaKeyFor(decodedSecret);
        this.expirationTime = expirationTime;

        this.jwtParser = Jwts.parser()
                .verifyWith(this.key)
                .build();
    }

    // GENERATE TOKEN
    public String generateToken(
            String email,
            String role,
            int tokenVersion) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email cannot be null or empty"
            );
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException(
                    "Role cannot be null or empty"
            );
        }

        if (tokenVersion < 0) {
            throw new IllegalArgumentException(
                    "Token version cannot be negative"
            );
        }

        long currentTime = System.currentTimeMillis();

        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("tokenVersion", tokenVersion)
                .issuedAt(new Date(currentTime))
                .expiration(new Date(currentTime + expirationTime))
                .signWith(key)
                .compact();
    }

    // EXTRACT EMAIL
    public String extractEmail(String token) {

        return jwtParser
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    // EXTRACT ROLE
    public String extractRole(String token) {

        return jwtParser
                .parseSignedClaims(token)
                .getPayload()
                .get("role", String.class);
    }

    // EXTRACT TOKEN VERSION
    public Integer extractTokenVersion(String token) {

        Object version = jwtParser
                .parseSignedClaims(token)
                .getPayload()
                .get("tokenVersion");

        if (!(version instanceof Number)) {
            return null;
        }

        return ((Number) version).intValue();
    }

    // VALIDATE TOKEN
    public boolean isTokenValid(String token) {

        if (token == null || token.isBlank()) {
            return false;
        }

        try {
            jwtParser.parseSignedClaims(token);
            return true;

        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
