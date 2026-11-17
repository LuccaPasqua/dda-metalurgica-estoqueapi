package br.org.sesisenai.estoqueapi.config;

import br.org.sesisenai.estoqueapi.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private static final Logger logger = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey signKey;
    private final Duration expiration;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration.hour:24}") long expirationHours
    ) {
        // HMAC SHA-256 exige chave de pelo menos 256 bits: se o JWT_SECRET for curto,
        // a aplicação nem sobe (WeakKeyException), em vez de rodar com uma chave fraca.
        this.signKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = Duration.ofHours(expirationHours);
    }

    public IssuedToken generateToken(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(expiration);

        String token = Jwts.builder()
                .subject(user.getEmail())
                .claim("id", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signKey)
                .compact();

        return new IssuedToken(token, expiresAt);
    }

    // Valida assinatura e expiração e extrai os dados numa única passada.
    public Optional<TokenClaims> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            if (claims.getSubject() == null || claims.getIssuedAt() == null) {
                return Optional.empty();
            }

            return Optional.of(new TokenClaims(claims.getSubject(), claims.getIssuedAt().toInstant()));
        } catch (ExpiredJwtException e) {
            logger.debug("Token expirado: {}", e.getMessage());
        } catch (JwtException | IllegalArgumentException e) {
            logger.debug("Token inválido: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public Duration getExpiration() {
        return expiration;
    }

    public record IssuedToken(String token, Instant expiresAt) {
    }

    public record TokenClaims(String email, Instant issuedAt) {
    }
}
