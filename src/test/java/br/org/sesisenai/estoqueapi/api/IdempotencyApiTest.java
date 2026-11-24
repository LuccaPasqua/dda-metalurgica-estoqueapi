package br.org.sesisenai.estoqueapi.api;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Idempotency-Key nos POST que alteram o estoque.
class IdempotencyApiTest extends ApiTestSupport {

    private static final String KEY = "Idempotency-Key";

    private Map<String, Object> entrada(Long productId, int quantity) {
        return Map.of("productId", productId, "type", "IN", "motive", "INVENTORY_ADJUSTMENT", "quantity", quantity);
    }

    @Test
    void mesmaChaveNaoDuplicaAMovimentacao() throws Exception {
        Long productId = createProduct();
        String key = UUID.randomUUID().toString();

        MvcResult first = mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), entrada(productId, 10))
                        .header(KEY, key))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist("Idempotent-Replayed"))
                .andReturn();

        // Reenvio (ex.: clique duplo ou nova tentativa após falha de rede)
        MvcResult second = mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), entrada(productId, 10))
                        .header(KEY, key))
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andReturn();

        assertThat(idOf(second)).isEqualTo(idOf(first));
        assertThat(second.getResponse().getHeader("Location")).isEqualTo(first.getResponse().getHeader("Location"));

        mockMvc.perform(as(managerToken, get(API + "/products/" + productId)))
                .andExpect(jsonPath("$.currentQuantity").value(10));
        mockMvc.perform(as(managerToken, get(API + "/movements").param("productId", productId.toString())))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void semChaveCadaRequisicaoEUmaNovaOperacao() throws Exception {
        Long productId = createProduct();

        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), entrada(productId, 2)))
                .andExpect(status().isCreated());
        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), entrada(productId, 2)))
                .andExpect(status().isCreated());

        mockMvc.perform(as(managerToken, get(API + "/products/" + productId)))
                .andExpect(jsonPath("$.currentQuantity").value(4));
    }

    @Test
    void mesmaChaveComOutroCorpoRetorna422() throws Exception {
        Long productId = createProduct();
        String key = UUID.randomUUID().toString();

        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), entrada(productId, 1)).header(KEY, key))
                .andExpect(status().isCreated());

        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), entrada(productId, 99)).header(KEY, key))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));

        mockMvc.perform(as(managerToken, get(API + "/products/" + productId)))
                .andExpect(jsonPath("$.currentQuantity").value(1));
    }

    @Test
    void operacaoQueFalhouPodeSerRepetidaComAMesmaChave() throws Exception {
        Long productId = createProduct();
        String key = UUID.randomUUID().toString();
        Map<String, Object> saida = Map.of("productId", productId, "type", "OUT", "motive", "LOSS", "quantity", 5);

        // Sem saldo: 409, nada é gravado para a chave
        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), saida).header(KEY, key))
                .andExpect(status().isConflict());

        addStock(productId, 5);

        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), saida).header(KEY, key))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist("Idempotent-Replayed"));
    }

    @Test
    void chaveEmFormatoInvalidoRetorna400() throws Exception {
        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), entrada(createProduct(), 1))
                        .header(KEY, "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void chaveValePorUsuario() throws Exception {
        Long productId = createProduct();
        String key = UUID.randomUUID().toString();

        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), entrada(productId, 3)).header(KEY, key))
                .andExpect(status().isCreated());
        mockMvc.perform(withJson(as(managerToken, post(API + "/movements")), entrada(productId, 3)).header(KEY, key))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist("Idempotent-Replayed"));

        mockMvc.perform(as(managerToken, get(API + "/products/" + productId)))
                .andExpect(jsonPath("$.currentQuantity").value(6));
    }

    @Test
    void requisicaoDeCompraELoteSaoIdempotentes() throws Exception {
        Long productId = createProduct();
        Long supplierId = createSupplier();
        Map<String, Object> item = Map.of("productId", productId, "supplierId", supplierId, "quantity", 7);

        String key = UUID.randomUUID().toString();
        MvcResult first = mockMvc.perform(withJson(as(operatorToken, post(API + "/purchase-requests")), item).header(KEY, key))
                .andExpect(status().isCreated()).andReturn();
        MvcResult second = mockMvc.perform(withJson(as(operatorToken, post(API + "/purchase-requests")), item).header(KEY, key))
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andReturn();
        assertThat(idOf(second)).isEqualTo(idOf(first));

        String batchKey = UUID.randomUUID().toString();
        Map<String, Object> batch = Map.of("items", List.of(item, item));
        mockMvc.perform(withJson(as(operatorToken, post(API + "/purchase-requests/batch")), batch).header(KEY, batchKey))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(withJson(as(operatorToken, post(API + "/purchase-requests/batch")), batch).header(KEY, batchKey))
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.length()").value(2));

        // 1 avulsa + 2 do lote: os reenvios não criaram nada
        mockMvc.perform(as(managerToken, get(API + "/purchase-requests")))
                .andExpect(jsonPath("$[?(@.productId == " + productId + ")]", org.hamcrest.Matchers.hasSize(3)));
    }
}
