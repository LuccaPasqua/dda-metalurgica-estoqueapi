package br.org.sesisenai.estoqueapi.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;


@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Dados inválidos que passaram pelo Bean Validation mas foram barrados no service (HTTP 400 - Bad request)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<StandardError> handleIlegalArgument(IllegalArgumentException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;

        logger.warn("Requisição inválida | {} {} | {}", request.getMethod(), request.getRequestURI(), e.getMessage());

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

    // Requisição válida que conflita com o estado atual dos dados (HTTP 409 - Conflict)
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<StandardError> handleBusinessRule(BusinessRuleException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;

        logger.warn("Regra de negócio violada | {} {} | {}", request.getMethod(), request.getRequestURI(), e.getMessage());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Regra de negócio violada",
                e.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    // Idempotency-Key reaproveitada com outro corpo/endpoint (HTTP 422 - Unprocessable Entity)
    @ExceptionHandler(IdempotencyKeyReuseException.class)
    public ResponseEntity<StandardError> handleIdempotencyKeyReuse(IdempotencyKeyReuseException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.UNPROCESSABLE_ENTITY;

        logger.warn("Idempotency-Key reutilizada | {} {} | {}", request.getMethod(), request.getRequestURI(), e.getMessage());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Chave de idempotência reutilizada",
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

    // Login com e-mail/senha inválidos (HTTP 401 - Unauthorized)
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<StandardError> handleInvalidCredentials(InvalidCredentialsException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.UNAUTHORIZED;

        logger.warn("Falha de login | {} | IP {}", request.getRequestURI(), request.getRemoteAddr());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Não autenticado",
                e.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    // Login bloqueado temporariamente por excesso de tentativas (HTTP 429 - Too Many Requests)
    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ResponseEntity<StandardError> handleTooManyLoginAttempts(TooManyLoginAttemptsException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.TOO_MANY_REQUESTS;

        logger.warn("Login bloqueado por excesso de tentativas | IP {}", request.getRemoteAddr());

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Muitas tentativas",
                e.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(status)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, e.getRetryAfter().toSeconds())))
                .body(err);
    }

    // Trata erros genéricos não esperados (HTTP 500 - Internal Server Error)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<StandardError> handleGenericException(Exception e, HttpServletRequest request) {
        // Exceções do próprio Spring MVC (rota inexistente, método não suportado, parâmetro faltando...)
        // já sabem o status certo: não podem virar 500.
        if (e instanceof ErrorResponse errorResponse && errorResponse.getStatusCode().is4xxClientError()) {
            return handleSpringMvcException(e, errorResponse.getStatusCode(), request);
        }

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

    private ResponseEntity<StandardError> handleSpringMvcException(
        Exception e, HttpStatusCode statusCode, HttpServletRequest request
    ) {
        logger.warn("Requisição recusada pelo Spring MVC ({}) | {} {} | {}",
                statusCode.value(), request.getMethod(), request.getRequestURI(), e.getMessage());

        String error;
        String message;
        switch (statusCode.value()) {
            case 404 -> {
                error = "Recurso Não Encontrado";
                message = "O endpoint solicitado não existe.";
            }
            case 405 -> {
                error = "Método Não Permitido";
                message = "Este endpoint não aceita o método " + request.getMethod() + ".";
            }
            case 406 -> {
                error = "Formato Não Aceito";
                message = "O formato de resposta solicitado não é suportado.";
            }
            case 415 -> {
                error = "Tipo de Conteúdo Não Suportado";
                message = "Envie o corpo da requisição em JSON (Content-Type: application/json).";
            }
            default -> {
                error = "Requisição Inválida";
                message = "Requisição inválida: verifique os parâmetros enviados.";
            }
        }

        StandardError err = new StandardError(
                Instant.now(),
                statusCode.value(),
                error,
                message,
                request.getRequestURI()
        );

        return ResponseEntity.status(statusCode).body(err);
    }
}
