package br.org.sesisenai.estoqueapi.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

// 401 = "faça login de novo" (o frontend usa esse status para encerrar a sessão).
@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final JsonErrorWriter errorWriter;

    public CustomAuthenticationEntryPoint(JsonErrorWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        errorWriter.write(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                "Não autenticado",
                "Autenticação necessária ou sessão expirada."
        );
    }
}
