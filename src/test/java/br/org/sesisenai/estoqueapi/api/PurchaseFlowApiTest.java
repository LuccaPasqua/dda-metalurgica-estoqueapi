package br.org.sesisenai.estoqueapi.api;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Fluxo completo da requisição de compra e regras de estoque, de ponta a ponta pela API.
class PurchaseFlowApiTest extends ApiTestSupport {

    @Test
    void criarAprovarReceberGeraEntradaNoEstoque() throws Exception {
        Long productId = createProduct();
        Long supplierId = createSupplier();

        // 1. Operador cria a requisição (PENDING)
        MvcResult created = mockMvc.perform(withJson(as(operatorToken, post(API + "/purchase-requests")),
                        Map.of("productId", productId, "supplierId", supplierId, "quantity", 12)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString(API + "/purchase-requests/")))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        Long requestId = idOf(created);

        // 2. Gestor aprova (APPROVED)
        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/" + requestId + "/approve")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 3. Gestor recebe (RECEIVED) e o saldo sobe
        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/" + requestId + "/receive")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECEIVED"));

        mockMvc.perform(as(managerToken, get(API + "/products/" + productId)))
                .andExpect(jsonPath("$.currentQuantity").value(12));

        // 4. A entrada aparece no histórico, vinculada à compra
        mockMvc.perform(as(managerToken, get(API + "/movements").param("productId", productId.toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("IN"))
                .andExpect(jsonPath("$.content[0].motive").value("PURCHASE"))
                .andExpect(jsonPath("$.content[0].purchaseRequestId").value(requestId));
    }

    @Test
    void transicoesInvalidasRetornam409ESemEntradaEmDobro() throws Exception {
        Long productId = createProduct();
        Long requestId = idOf(mockMvc.perform(withJson(as(managerToken, post(API + "/purchase-requests")),
                        Map.of("productId", productId, "supplierId", createSupplier(), "quantity", 5)))
                .andExpect(status().isCreated()).andReturn());

        // Receber antes de aprovar
        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/" + requestId + "/receive")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/" + requestId + "/approve")))
                .andExpect(status().isOk());
        // Aprovar de novo
        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/" + requestId + "/approve")))
                .andExpect(status().isConflict());

        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/" + requestId + "/receive")))
                .andExpect(status().isOk());
        // Receber de novo não lança a entrada duas vezes
        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/" + requestId + "/receive")))
                .andExpect(status().isConflict());
        // Cancelar o que já foi recebido
        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/" + requestId + "/cancel")))
                .andExpect(status().isConflict());

        mockMvc.perform(as(managerToken, get(API + "/products/" + productId)))
                .andExpect(jsonPath("$.currentQuantity").value(5));
    }

    @Test
    void operadorNaoAprovaRequisicao() throws Exception {
        Long requestId = idOf(mockMvc.perform(withJson(as(operatorToken, post(API + "/purchase-requests")),
                        Map.of("productId", createProduct(), "supplierId", createSupplier(), "quantity", 1)))
                .andExpect(status().isCreated()).andReturn());

        mockMvc.perform(as(operatorToken, patch(API + "/purchase-requests/" + requestId + "/approve")))
                .andExpect(status().isForbidden());
    }

    @Test
    void requisicaoComQuantidadeInvalidaRetorna400() throws Exception {
        mockMvc.perform(withJson(as(operatorToken, post(API + "/purchase-requests")),
                        Map.of("productId", createProduct(), "supplierId", createSupplier(), "quantity", 0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requisicaoInexistenteRetorna404() throws Exception {
        mockMvc.perform(as(managerToken, patch(API + "/purchase-requests/999999/approve")))
                .andExpect(status().isNotFound());
    }

    @Test
    void saidaMaiorQueOSaldoRetorna409ENaoAlteraOEstoque() throws Exception {
        Long productId = createProduct();
        addStock(productId, 3);

        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), Map.of(
                        "productId", productId, "type", "OUT", "motive", "PRODUCTION_CONSUMPTION", "quantity", 8)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Estoque insuficiente")));

        mockMvc.perform(as(managerToken, get(API + "/products/" + productId)))
                .andExpect(jsonPath("$.currentQuantity").value(3));
    }

    @Test
    void motivoIncompativelComOTipoRetorna400() throws Exception {
        mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), Map.of(
                        "productId", createProduct(), "type", "OUT", "motive", "PURCHASE", "quantity", 1)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void movimentacaoCriadaPodeSerConsultadaPeloLocation() throws Exception {
        Long productId = createProduct();
        MvcResult created = mockMvc.perform(withJson(as(operatorToken, post(API + "/movements")), Map.of(
                        "productId", productId, "type", "IN", "motive", "INVENTORY_ADJUSTMENT", "quantity", 4)))
                .andExpect(status().isCreated())
                .andReturn();

        String location = created.getResponse().getHeader("Location");
        String path = location.substring(location.indexOf(API));

        mockMvc.perform(as(operatorToken, get(path)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(idOf(created)))
                .andExpect(jsonPath("$.productId").value(productId));
    }
}
