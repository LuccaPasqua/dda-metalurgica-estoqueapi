package br.org.sesisenai.estoqueapi.config;
import br.org.sesisenai.estoqueapi.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Service
public class JwtService {
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration.hour:24}")
    private Long expirationHours;

    private static final Logger logger = LoggerFactory.getLogger(JwtService.class);

    // Converte a string da chave em um objeto criptográfico seguro (HMAC SHA-256)
    private SecretKey getSignKey(){
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // GERAÇÃO DO TOKEN
    public String generateToken(User user){
        Instant now = Instant.now();
        Instant expiration = now.plus(expirationHours, ChronoUnit.HOURS);

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("id", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(getSignKey())
                .compact();
    }



    // EXTRAÇÃO DE DADOS(Quando o usuário faz uma requisição)
    // public String extractEmail(String token){
    //     try {
    //         Claims claims = Jwts.parser()
    //             .verifyWith(getSignKey())
    //             .build()
    //             .parseSignedClaims(token)
    //             .getPayload();

    //         return claims.getSubject();   
    //     } catch (Exception e) {
    //         throw new IllegalArgumentException("Não foi possível validar esse token!"+e.getMessage());
    //     }
    // }

    // // VALIDAção TOKEN
    // public boolean isTokenValid(String token){
    //     try{
    //         Jwts.parser()
    //                 .verifyWith(getSignKey())
    //                 .build()
    //                 .parseSignedClaims(token);
    //         return true;  //Se não lançou exceção, o token foi assinado por nós e não expirou
    //     } catch (Exception e) {
    //         return false;
    //     }
    // }

    public Optional<String> extractEmailIfValid(String token){
        try {
            Claims claims = Jwts.parser()
                .verifyWith(getSignKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
                
            return Optional.ofNullable(claims.getSubject());
        } catch (ExpiredJwtException e) {
            logger.debug("Token expirado: {}", e.getMessage());
        } catch(JwtException | IllegalArgumentException e){
            logger.debug("Token inválido: {}", e.getMessage());
        }
        return Optional.empty();
    }
}
