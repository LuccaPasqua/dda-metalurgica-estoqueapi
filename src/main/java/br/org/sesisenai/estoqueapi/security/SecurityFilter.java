package br.org.sesisenai.estoqueapi.security;

import br.org.sesisenai.estoqueapi.config.JwtService;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    // Proteção CSRF para a sessão em cookie: o navegador só deixa outra origem enviar esse
    // cabeçalho se o CORS permitir (e ele só permite o frontend). Somado ao SameSite=Strict
    // do cookie, um site malicioso não consegue disparar ações em nome do usuário logado.
    static final String CSRF_HEADER = "X-Requested-With";
    static final String CSRF_HEADER_VALUE = "XMLHttpRequest";
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final AuthCookieService cookieService;
    private final JsonErrorWriter errorWriter;

    public SecurityFilter(
            JwtService jwtService,
            UserRepository userRepository,
            AuthCookieService cookieService,
            JsonErrorWriter errorWriter
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.cookieService = cookieService;
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        // Integrações (Swagger, ERP) mandam "Authorization: Bearer"; o navegador usa o cookie.
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        boolean fromCookie = authHeader == null;
        String token = fromCookie ? cookieService.read(request).orElse(null) : recoverBearerToken(authHeader);

        if (token != null) {
            Optional<User> authenticatedUser = authenticate(token);

            if (authenticatedUser.isEmpty()) {
                if (fromCookie) {
                    // Cookie expirado/inválido: remove do navegador para não ser reenviado.
                    response.addHeader(HttpHeaders.SET_COOKIE, cookieService.clear().toString());
                }
            } else {
                if (fromCookie && isUnsafe(request) && !hasCsrfHeader(request)) {
                    errorWriter.write(
                            request,
                            response,
                            HttpStatus.FORBIDDEN,
                            "Requisição bloqueada",
                            "Cabeçalho " + CSRF_HEADER + " ausente (proteção contra CSRF)."
                    );
                    return;
                }

                User user = authenticatedUser.get();
                var authorities = Collections.singletonList(
                        new SimpleGrantedAuthority("ROLE_" + user.getRole().name())
                );
                var authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }

    private Optional<User> authenticate(String token) {
        return jwtService.parse(token)
                .flatMap(claims -> userRepository.findByEmail(claims.email())
                        .filter(user -> user.getDeactivatedAt() == null)
                        .filter(user -> isIssuedAfterPasswordChange(claims.issuedAt(), user)));
    }

    // Ao trocar ou redefinir a senha, tokens emitidos antes disso deixam de valer
    // (derruba sessões abertas em outros computadores).
    private boolean isIssuedAfterPasswordChange(Instant issuedAt, User user) {
        if (user.getPasswordChangedAt() == null) {
            return true;
        }
        Instant changedAt = user.getPasswordChangedAt()
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .truncatedTo(ChronoUnit.SECONDS);
        return !issuedAt.isBefore(changedAt);
    }

    private String recoverBearerToken(String authHeader) {
        if (!authHeader.startsWith("Bearer ")) {
            return null;
        }
        return authHeader.substring(7);
    }

    private boolean isUnsafe(HttpServletRequest request) {
        return !SAFE_METHODS.contains(request.getMethod());
    }

    private boolean hasCsrfHeader(HttpServletRequest request) {
        return CSRF_HEADER_VALUE.equalsIgnoreCase(request.getHeader(CSRF_HEADER));
    }
}
