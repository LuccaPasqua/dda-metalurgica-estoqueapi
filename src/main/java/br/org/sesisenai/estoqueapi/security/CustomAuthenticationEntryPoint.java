package br.org.sesisenai.estoqueapi.security;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.io.IOException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.core.exc.StreamWriteException;
import com.fasterxml.jackson.databind.DatabindException;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.org.sesisenai.estoqueapi.exception.StandardError;

@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

   private final ObjectMapper objectMapper;

   public CustomAuthenticationEntryPoint(ObjectMapper objectMapper){
      this.objectMapper = objectMapper;
   }

   @Override
   public void commence(
      HttpServletRequest request, 
      HttpServletResponse response,
      org.springframework.security.core.AuthenticationException authException
   ) throws IOException, StreamWriteException, DatabindException, java.io.IOException {
     StandardError err = new StandardError(
         Instant.now(),
         HttpStatus.UNAUTHORIZED.value(),
         "Não autenticado",
         "Autenticação necessária ou token inválido.",
         request.getRequestURI()
     );

     response.setStatus(HttpStatus.UNAUTHORIZED.value());
     response.setContentType(MediaType.APPLICATION_JSON_VALUE);
     response.setCharacterEncoding("UTF-8");
     objectMapper.writeValue(response.getWriter(), err);
   }
}