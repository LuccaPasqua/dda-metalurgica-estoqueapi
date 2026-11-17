package br.org.sesisenai.estoqueapi.security;

import br.org.sesisenai.estoqueapi.config.JwtService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.WebUtils;

import java.time.Duration;
import java.util.Optional;

// Sessão do navegador: o JWT viaja num cookie HttpOnly, que o JavaScript da página não consegue ler.
// Assim, mesmo que algum script malicioso rode no frontend (XSS), ele não consegue roubar o token.
@Component
public class AuthCookieService {

    private static final String COOKIE_PATH = "/api";

    private final String cookieName;
    private final boolean secure;
    private final String sameSite;
    private final Duration maxAge;

    public AuthCookieService(
            @Value("${app.auth.cookie.name:dda_session}") String cookieName,
            @Value("${app.auth.cookie.secure:true}") boolean secure,
            @Value("${app.auth.cookie.same-site:Strict}") String sameSite,
            JwtService jwtService
    ) {
        this.cookieName = cookieName;
        this.secure = secure;
        this.sameSite = sameSite;
        this.maxAge = jwtService.getExpiration();
    }

    public ResponseCookie create(String token) {
        return baseCookie(token).maxAge(maxAge).build();
    }

    public ResponseCookie clear() {
        return baseCookie("").maxAge(Duration.ZERO).build();
    }

    public Optional<String> read(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, cookieName);
        return Optional.ofNullable(cookie)
                .map(Cookie::getValue)
                .filter(StringUtils::hasText);
    }

    private ResponseCookie.ResponseCookieBuilder baseCookie(String value) {
        return ResponseCookie.from(cookieName, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(COOKIE_PATH);
    }
}
