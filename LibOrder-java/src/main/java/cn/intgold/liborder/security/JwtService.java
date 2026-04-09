package cn.intgold.liborder.security;

import cn.intgold.liborder.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final AppProperties appProperties;

    private SecretKey key() {
        byte[] bytes = appProperties.getJwtSecret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(bytes, 0, padded, 0, Math.min(bytes.length, 32));
            return Keys.hmacShaKeyFor(padded);
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public String createUserToken(String openId) {
        long exp = System.currentTimeMillis() + appProperties.getJwtUserExpireDays() * 86400_000L;
        return Jwts.builder()
                .subject(openId)
                .claim("typ", "user")
                .expiration(new Date(exp))
                .signWith(key())
                .compact();
    }

    public String parseUserOpenId(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            Claims c = Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
            if (!"user".equals(c.get("typ"))) {
                return null;
            }
            return c.getSubject();
        } catch (JwtException e) {
            return null;
        }
    }

    public String createWebToken(String subject, String role) {
        long exp = System.currentTimeMillis() + appProperties.getAdminTokenExpireSeconds() * 1000L;
        return Jwts.builder()
                .subject(subject)
                .claim("typ", "web")
                .claim("role", role)
                .expiration(new Date(exp))
                .signWith(key())
                .compact();
    }

    public Claims parseWebToken(String token) {
        if (token == null || token.isBlank()) return null;
        try {
            Claims c = Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
            if (!"web".equals(c.get("typ"))) return null;
            return c;
        } catch (JwtException e) {
            return null;
        }
    }
}
