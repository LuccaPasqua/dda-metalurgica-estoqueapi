package br.org.sesisenai.estoqueapi.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Resposta já entregue para uma Idempotency-Key. Se o cliente reenviar a mesma requisição
// (clique duplo, nova tentativa após falha de rede), a API devolve esta resposta em vez de repetir a operação.
// A chave vale por usuário: a unicidade (idempotency_key, user_id) também barra duas requisições simultâneas.
@Entity
@Table(
        name = "idempotency_record",
        uniqueConstraints = @UniqueConstraint(name = "uk_idempotency_key_user", columnNames = {"idempotency_key", "user_id"}),
        indexes = @Index(name = "idx_idempotency_created_at", columnList = "created_at")
)
public class IdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    // Método + rota (ex.: "POST /api/v1/movements"): a mesma chave não pode ser usada em outro endpoint.
    @Column(nullable = false, length = 150)
    private String endpoint;

    // SHA-256 do corpo da requisição: a mesma chave não pode ser usada com outros dados.
    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "response_status", nullable = false)
    private int responseStatus;

    @Column(name = "response_body", columnDefinition = "text")
    private String responseBody;

    @Column(length = 500)
    private String location;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public IdempotencyRecord() {
    }

    public Long getId() {
        return id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public void setRequestHash(String requestHash) {
        this.requestHash = requestHash;
    }

    public int getResponseStatus() {
        return responseStatus;
    }

    public void setResponseStatus(int responseStatus) {
        this.responseStatus = responseStatus;
    }

    public String getResponseBody() {
        return responseBody;
    }

    public void setResponseBody(String responseBody) {
        this.responseBody = responseBody;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
