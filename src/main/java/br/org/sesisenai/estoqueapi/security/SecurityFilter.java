package br.org.sesisenai.estoqueapi.security;

import br.org.sesisenai.estoqueapi.config.JwtService;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Optional;


@Component
public class SecurityFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserRepository userRepository;


    public SecurityFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String token = recoverToken(request);

        if(token != null && jwtService.isTokenValid(token)){
            String email = jwtService.extractEmail(token);

            Optional<User> userOpt = userRepository.findByEmail(email);

            if( userOpt.isPresent()){
                User user = userOpt.get();
                // Converte a Role do seu Enum para o padrão que o Spring entende (ex: "ROLE_ADMIN")
                var authorities = Collections.singletonList(
                        new SimpleGrantedAuthority("ROLE_"+ user.getRole().name())
                );

                // Cria o objeto de autenticação
                var authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);

                // Força o login desse usuário no contexto do Spring para a requisição atual
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        // Converte a Role do seu Enum para o padrão que o Spring entende (ex: "ROLE_ADMIN")
        filterChain.doFilter(request,response);
    }


    private String recoverToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");

        if(authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }

        return authHeader.substring(7);
    }
}
