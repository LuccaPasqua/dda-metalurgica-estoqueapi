package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.entity.IdempotencyRecord;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.exception.IdempotencyKeyReuseException;
import br.org.sesisenai.estoqueapi.repository.IdempotencyRecordRepository;
import br.org.sesisenai.estoqueapi.util.TokenUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.regex.Pattern;

// Idempotência dos POST que alteram o estoque (movimentações e requisições de compra).
//
// O cliente gera uma chave única (UUID) por operação e a envia no cabeçalho Idempotency-Key.
// - Primeira vez: executa a operação e grava a resposta junto com a chave, na MESMA transação.
// - Mesma chave de novo: devolve a resposta gravada, sem executar nada (cabeçalho Idempotent-Replayed: true).
// - Mesma chave com outro corpo ou em outro endpoint: 422.
// - Duas requisições simultâneas com a mesma chave: a unicidade (chave, usuário) no banco faz a segunda falhar
//   e ser desfeita por inteiro; ela então devolve a resposta da primeira.
// Se a operação falhar (400, 404, 409...), nada é gravado e o cliente pode tentar de novo com a mesma chave.
@Service
public class IdempotencyService {

    public static final String HEADER = "Idempotency-Key";
    public static final String REPLAYED_HEADER = "Idempotent-Replayed";

    static final Duration TTL = Duration.ofHours(24);
    private static final Pattern KEY_FORMAT = Pattern.compile("^[A-Za-z0-9_-]{8,100}$");

    private static final Logger logger = LoggerFactory.getLogger(IdempotencyService.class);

    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public IdempotencyService(
            IdempotencyRecordRepository repository,
            ObjectMapper objectMapper,
            TransactionTemplate transactionTemplate
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionTemplate;
    }

    public <T> ResponseEntity<T> execute(
            String key,
            User user,
            String endpoint,
            Object requestBody,
            TypeReference<T> responseType,
            Supplier<ResponseEntity<T>> operation
    ) {
        // O cabeçalho é opcional (integrações antigas continuam funcionando); o frontend sempre envia.
        if (key == null) {
            return operation.get();
        }
        if (!KEY_FORMAT.matcher(key).matches()) {
            throw new IllegalArgumentException(
                    "Idempotency-Key inválida: use de 8 a 100 caracteres (letras, números, '-' ou '_'), por exemplo um UUID.");
        }

        String requestHash = TokenUtils.sha256(toJson(requestBody));

        Optional<ResponseEntity<T>> replay = findReplay(key, user, endpoint, requestHash, responseType);
        if (replay.isPresent()) {
            return replay.get();
        }

        try {
            return transactionTemplate.execute(status -> {
                ResponseEntity<T> response = operation.get();
                repository.saveAndFlush(toRecord(key, user, endpoint, requestHash, response));
                return response;
            });
        } catch (RuntimeException e) {
            // Outra requisição com a mesma chave terminou primeiro: esta foi desfeita e devolve a resposta dela.
            // Sem resposta gravada, o erro é da própria operação (400, 404, 409...) e segue para o cliente.
            return findReplay(key, user, endpoint, requestHash, responseType).orElseThrow(() -> e);
        }
    }

    // Chaves expiram em 24 h: depois disso, ninguém reenvia a mesma requisição.
    @Scheduled(cron = "0 0 3 * * *")
    public void purgeExpired() {
        int removed = repository.deleteCreatedBefore(LocalDateTime.now().minus(TTL));
        logger.info("Chaves de idempotência expiradas removidas: {}", removed);
    }

    private <T> Optional<ResponseEntity<T>> findReplay(
            String key, User user, String endpoint, String requestHash, TypeReference<T> responseType
    ) {
        Optional<IdempotencyRecord> found = repository.findByIdempotencyKeyAndUserId(key, user.getId());
        if (found.isEmpty()) {
            return Optional.empty();
        }

        IdempotencyRecord record = found.get();
        if (record.getCreatedAt().isBefore(LocalDateTime.now().minus(TTL))) {
            repository.delete(record);
            return Optional.empty();
        }
        if (!record.getEndpoint().equals(endpoint) || !record.getRequestHash().equals(requestHash)) {
            throw new IdempotencyKeyReuseException(
                    "Esta Idempotency-Key já foi usada em outra operação. Gere uma nova chave para uma nova operação.");
        }

        logger.info("Requisição repetida com a mesma Idempotency-Key | {} | usuário {}", endpoint, user.getId());

        ResponseEntity.BodyBuilder builder = ResponseEntity.status(HttpStatus.valueOf(record.getResponseStatus()))
                .header(REPLAYED_HEADER, "true");
        if (record.getLocation() != null) {
            builder.header(HttpHeaders.LOCATION, record.getLocation());
        }
        return Optional.of(builder.body(fromJson(record.getResponseBody(), responseType)));
    }

    private IdempotencyRecord toRecord(
            String key, User user, String endpoint, String requestHash, ResponseEntity<?> response
    ) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(key);
        record.setUserId(user.getId());
        record.setEndpoint(endpoint);
        record.setRequestHash(requestHash);
        record.setResponseStatus(response.getStatusCode().value());
        record.setResponseBody(response.getBody() != null ? toJson(response.getBody()) : null);
        record.setLocation(response.getHeaders().getFirst(HttpHeaders.LOCATION));
        record.setCreatedAt(LocalDateTime.now());
        return record;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar para a idempotência", e);
        }
    }

    private <T> T fromJson(String json, TypeReference<T> type) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao ler a resposta gravada da idempotência", e);
        }
    }
}
