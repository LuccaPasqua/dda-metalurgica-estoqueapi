package br.org.sesisenai.estoqueapi.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

// 403 negado ainda na cadeia de filtros (o @PreAuthorize dos controllers cai no GlobalExceptionHandler).
@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final JsonErrorWriter errorWriter;

    public CustomAccessDeniedHandler(JsonErrorWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        errorWriter.write(
                request,
                response,
                HttpStatus.FORBIDDEN,
                "Acesso restrito",
                "Você não tem acesso a esse endpoint"
        );
    }
}
