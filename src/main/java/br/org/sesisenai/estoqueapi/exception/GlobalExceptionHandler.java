package br.org.sesisenai.estoqueapi.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;


@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Tratar violações de regras de negócio HTTP 400 - Bad request
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<StandardError> handleIlegalArgument(IllegalArgumentException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;

        logger.warn("Regra de negócio violada | {} {} | {}", request.getMethod(), request.getRequestURI(), e.getMessage());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Requisição Inválida",
                e.getMessage(),
                request.getRequestURI()
        );


        return ResponseEntity.status(status).body(err);
    }

    // Trata entidades/recursos não encontrados (HTTP 404 - Not Found)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<StandardError> handleResourceNotFound(ResourceNotFoundException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.NOT_FOUND;

        logger.warn("Recurso não encontrado | {} {} | {}", request.getMethod(), request.getRequestURI(), e.getMessage());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Recurso Não Encontrado",
                e.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    // Trata erros de validação do @Valid / Bean Validation (HTTP 400 - Bad Request)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<StandardError> handleValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;


        // Captura o primeiro erro de campo formatado (ex: "quantity: deve ser maior que zero")
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Erro de validação nos campos informados.");

        logger.warn("Erro na validação | {} {} | {}", request.getMethod(), request.getRequestURI(), message);


        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Erro de Validação",
                message,
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    // Trata erros genéricos não esperados (HTTP 500 - Internal Server Error)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<StandardError> handleGenericException(Exception e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;

        logger.error("Erro inesperado capturado no metodo: {} | endpoint: {} ", request.getMethod() ,request.getRequestURI(), e);

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Erro Interno no Servidor",
                "Ocorreu um erro inesperado no servidor. Tente novamente mais tarde.",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<StandardError> handleAcessDenied(AccessDeniedException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.FORBIDDEN;

        logger.warn("Acesso negado | {} {} | {}", request.getMethod(), request.getRequestURI(), e.getMessage());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Acesso restrito",
                "Você não tem acesso a esse endpoint",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<StandardError> handleDataIntegrity(DataIntegrityViolationException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.CONFLICT;

        logger.warn("Erro de integridade dos dados no metodo: {} | endpoint: {}", request.getMethod(), request.getRequestURI(), e);

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Erro na integridade dos dados",
                "A operação viola uma regra de integridade, como registro duplicado ou em uso por outro registro.",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<StandardError> handleMessageNotReadable(HttpMessageNotReadableException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.BAD_REQUEST;

        logger.warn("Erro, o corpo da requisição não é um JSON válido ou um enum recebeu um valor que não existe. metodo: {} | endpoint: {}", request.getMethod(), request.getRequestURI(), e);

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Erro no corpo da requisição",
                "Corpo da requisição inválido: verifique o formato JSON e os valores informados",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<StandardError> handleFailedTransaction(
        OptimisticLockingFailureException e, HttpServletRequest request
    ){
        HttpStatus status = HttpStatus.CONFLICT;

        logger.warn("Erro na transação, outra transação ocorreu antes desta terminar. metodo: {} | endpoint: {}", request.getMethod(), request.getRequestURI(), e.getMessage());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Erro na transação",
                "O estoque foi alterado por outra operação. Tente novamente.",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<StandardError> handleTypeMismatch(
        MethodArgumentTypeMismatchException ex, HttpServletRequest request
    ) {
        // status 400, mensagem como: "Valor inválido para o parâmetro '" + ex.getName() + "'."
        HttpStatus status = HttpStatus.BAD_REQUEST;

        logger.warn("Erro, valor inválido para o parâmetro . metodo: {} | endpoint: {} | parametro: "+ ex.getName(), request.getMethod(), request.getRequestURI());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Erro no parâmetro",
                "Erro, valor inválido para o parâmetro.",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }
}
