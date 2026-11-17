package br.org.sesisenai.estoqueapi.api;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// CRUD de produtos, fornecedores e fabricantes pela API, incluindo os cenários de erro.
class CatalogApiTest extends ApiTestSupport {

    // ---------- Produtos ----------

    @Test
    void produtoCrudCompleto() throws Exception {
        Long manufacturerId = createManufacturer();
        String code = unique("P");

        MvcResult created = mockMvc.perform(withJson(as(managerToken, post(API + "/products")), productBody(code, manufacturerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.currentQuantity").value(0))
                .andReturn();
        Long id = idOf(created);

        mockMvc.perform(as(operatorToken, get(API + "/products/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manufacturerId").value(manufacturerId));

        Map<String, Object> changed = productBody(code, manufacturerId);
        changed.put("name", "Nome alterado");
        mockMvc.perform(withJson(as(managerToken, put(API + "/products/" + id)), changed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nome alterado"));

        mockMvc.perform(as(managerToken, delete(API + "/products/" + id)))
                .andExpect(status().isNoContent());

        mockMvc.perform(as(managerToken, get(API + "/products/" + id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value(API + "/products/" + id));
    }

    @Test
    void criarProdutoDevolveLocationDoRecurso() throws Exception {
        MvcResult created = mockMvc.perform(withJson(as(managerToken, post(API + "/products")), productBody(unique("P"), createManufacturer())))
                .andExpect(status().isCreated())
                .andReturn();

        org.hamcrest.MatcherAssert.assertThat(created.getResponse().getHeader("Location"),
                endsWith(API + "/products/" + idOf(created)));
    }

    @Test
    void produtoSemCamposObrigatoriosRetorna400NoFormatoPadrao() throws Exception {
        Map<String, Object> body = productBody(unique("P"), createManufacturer());
        body.put("name", "");

        mockMvc.perform(withJson(as(managerToken, post(API + "/products")), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Erro de Validação"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("name:")))
                .andExpect(jsonPath("$.path").value(API + "/products"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void codigoDeProdutoDuplicadoRetorna409() throws Exception {
        Long manufacturerId = createManufacturer();
        String code = unique("P");
        mockMvc.perform(withJson(as(managerToken, post(API + "/products")), productBody(code, manufacturerId)))
                .andExpect(status().isCreated());

        mockMvc.perform(withJson(as(managerToken, post(API + "/products")), productBody(code, manufacturerId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Regra de negócio violada"));
    }

    @Test
    void produtoComFabricanteInexistenteRetorna404() throws Exception {
        mockMvc.perform(withJson(as(managerToken, post(API + "/products")), productBody(unique("P"), 999_999L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void produtoComMovimentacaoNaoPodeSerExcluido() throws Exception {
        Long productId = createProduct();
        addStock(productId, 5);

        mockMvc.perform(as(managerToken, delete(API + "/products/" + productId)))
                .andExpect(status().isConflict());
    }

    @Test
    void operadorNaoCadastraProduto() throws Exception {
        mockMvc.perform(withJson(as(operatorToken, post(API + "/products")), productBody(unique("P"), createManufacturer())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void listagemEBuscaDeProdutosSaoPaginadas() throws Exception {
        String marker = unique("busca");
        Long manufacturerId = createManufacturer();
        for (int i = 0; i < 3; i++) {
            Map<String, Object> body = productBody(marker + "-" + i, manufacturerId);
            mockMvc.perform(withJson(as(managerToken, post(API + "/products")), body)).andExpect(status().isCreated());
        }

        mockMvc.perform(as(operatorToken, get(API + "/products").param("size", "2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(greaterThanOrEqualTo(3)));

        mockMvc.perform(as(operatorToken, get(API + "/products/search").param("q", marker.toUpperCase()).param("size", "2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].code").value(marker + "-0"));

        mockMvc.perform(as(operatorToken, get(API + "/products/search").param("code", marker + "-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].code").value(marker + "-1"));
    }

    // ---------- Fornecedores ----------

    @Test
    void fornecedorCrudCompleto() throws Exception {
        Long id = createSupplier();

        mockMvc.perform(as(operatorToken, get(API + "/suppliers/" + id)))
                .andExpect(status().isOk());

        Map<String, Object> changed = Map.of("name", "Fornecedor alterado", "contact", "novo@fornecedor.local");
        mockMvc.perform(withJson(as(managerToken, put(API + "/suppliers/" + id)), changed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Fornecedor alterado"));

        mockMvc.perform(as(managerToken, delete(API + "/suppliers/" + id)))
                .andExpect(status().isNoContent());

        mockMvc.perform(as(managerToken, get(API + "/suppliers/" + id)))
                .andExpect(status().isNotFound());
    }

    @Test
    void fornecedorComCnpjInvalidoRetorna400() throws Exception {
        Map<String, Object> body = Map.of("name", unique("Fornecedor"), "document", "11.222.333/0001-82", "contact", "x");

        mockMvc.perform(withJson(as(managerToken, post(API + "/suppliers")), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("document:")));
    }

    @Test
    void fornecedorComCnpjDuplicadoRetorna409() throws Exception {
        Map<String, Object> body = Map.of("name", unique("Fornecedor"), "document", "11.222.333/0001-81", "contact", "x");

        mockMvc.perform(withJson(as(managerToken, post(API + "/suppliers")), body))
                .andExpect(status().isCreated());
        mockMvc.perform(withJson(as(managerToken, post(API + "/suppliers")), body))
                .andExpect(status().isConflict());
    }

    // ---------- Fabricantes ----------

    @Test
    void fabricanteCrudCompleto() throws Exception {
        Long id = createManufacturer();

        mockMvc.perform(as(operatorToken, get(API + "/manufacturers/" + id)))
                .andExpect(status().isOk());

        Map<String, Object> changed = Map.of("name", "Fabricante alterado", "contact", "x");
        mockMvc.perform(withJson(as(managerToken, put(API + "/manufacturers/" + id)), changed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Fabricante alterado"));

        mockMvc.perform(as(managerToken, delete(API + "/manufacturers/" + id)))
                .andExpect(status().isNoContent());

        mockMvc.perform(as(managerToken, get(API + "/manufacturers/" + id)))
                .andExpect(status().isNotFound());
    }

    @Test
    void fabricanteSemNomeRetorna400() throws Exception {
        mockMvc.perform(withJson(as(managerToken, post(API + "/manufacturers")), Map.of("contact", "x")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void fabricanteComProdutosNaoPodeSerExcluido() throws Exception {
        Long manufacturerId = createManufacturer();
        mockMvc.perform(withJson(as(managerToken, post(API + "/products")), productBody(unique("P"), manufacturerId)))
                .andExpect(status().isCreated());

        mockMvc.perform(as(managerToken, delete(API + "/manufacturers/" + manufacturerId)))
                .andExpect(status().isConflict());
    }
}
