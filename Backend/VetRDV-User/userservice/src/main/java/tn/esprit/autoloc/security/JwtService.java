
package tn.esprit.autoloc.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.io.Decoders;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import tn.esprit.autoloc.entity.User;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    public String genererToken(String email) {
        return genererToken(email, null, null);
    }

    public String genererToken(User user) {
        return genererToken(user.getEmail(), user.getId(), user.getRole().name());
    }

    private String genererToken(String email, Long userId, String role) {

        SecretKey key = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret)
        );

        var builder = Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 86400000));
        if (userId != null) builder.claim("userId", userId);
        if (role != null) builder.claim("role", role);
        return builder.signWith(key).compact();
    }

    public String extraireEmail(String token) {

        SecretKey key = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret)
        );

        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public Long extraireUserId(String token) {
        return claims(token).get("userId", Long.class);
    }

    public String extraireRole(String token) {
        return claims(token).get("role", String.class);
    }

    private io.jsonwebtoken.Claims claims(String token) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
