package com.trizenai.photosharing.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Issues and validates two kinds of tokens:
 *  1. Regular login JWTs (uid, role) for Admin / Team Member users.
 *  2. Short-lived "gallery access" tokens handed to customers after a correct PIN,
 *     scoped to a single galleryId via the "type"/"gid" claims.
 * Both are signed with the same server-side secret but are never interchangeable
 * because of the "type" claim check.
 */
@Component
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    private static final long GALLERY_ACCESS_TTL_MS = 30 * 60 * 1000L; // 30 minutes

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String email, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", userId);
        claims.put("role", role);
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .claims(claims)
                .subject(email)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key())
                .compact();
    }

    public String generateGalleryAccessToken(Long galleryId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("gid", galleryId);
        claims.put("type", "gallery_access");
        Date now = new Date();
        Date expiry = new Date(now.getTime() + GALLERY_ACCESS_TTL_MS);
        return Jwts.builder()
                .claims(claims)
                .subject("gallery-access")
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key())
                .compact();
    }

    public Claims extractAllClaims(String token) {
        return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
    }

    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }

    public boolean isTokenValid(String token, String email) {
        try {
            return extractEmail(token).equals(email) && !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isTokenExpired(String token) {
        return extractAllClaims(token).getExpiration().before(new Date());
    }

    /** Validates and returns claims for a customer gallery-access token, enforcing the "type" claim. */
    public Claims extractGalleryAccessClaims(String token) {
        Claims claims = extractAllClaims(token); // throws JwtException/ExpiredJwtException if invalid/expired
        Object type = claims.get("type");
        if (!"gallery_access".equals(type)) {
            throw new io.jsonwebtoken.JwtException("Invalid access token type");
        }
        return claims;
    }
}
