package br.org.sesisenai.estoqueapi.api;

import br.org.sesisenai.estoqueapi.enums.RoleUser;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Convenções da API: versionamento na URL, nomes de recursos, status de criação e documentação OpenAPI.
class ApiConventionsTest extends ApiTestSupport {

    @Test
    void rotasFicamSobApiV1() throws Exception {
        mockMvc.perform(as(operatorToken, get(API + "/products")))
                .andExpect(status().isOk());

        // A rota sem versão não existe mais
        mockMvc.perform(as(operatorToken, get("/api/products")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void recursosRenomeadosParaOPlural() throws Exception {
        String adminToken = tokenFor(RoleUser.ADMIN);
        mockMvc.perform(as(managerToken, get(API + "/purchase-requests"))).andExpect(status().isOk());
        mockMvc.perform(as(managerToken, get(API + "/manufacturers"))).andExpect(status().isOk());
        mockMvc.perform(as(adminToken, get(API + "/invites"))).andExpect(status().isOk());

        mockMvc.perform(as(managerToken, get(API + "/request"))).andExpect(status().isNotFound());
        mockMvc.perform(as(managerToken, get(API + "/manufacturer"))).andExpect(status().isNotFound());
    }

    @Test
    void conviteCriadoRetorna201ComLocation() throws Exception {
        String adminToken = tokenFor(RoleUser.ADMIN);
        Map<String, Object> body = Map.of("email", unique("novo") + "@teste.local", "role", "OPERATOR");

        String location = mockMvc.perform(withJson(as(adminToken, post(API + "/invites")), body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(API + "/invites/")))
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(as(adminToken, get(location.substring(location.indexOf(API)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void documentacaoOpenApiCobreVersaoCodigosEErros() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths", hasKey(API + "/products")))
                .andExpect(jsonPath("$.paths", hasKey(API + "/purchase-requests/{id}/receive")))
                .andExpect(jsonPath("$.components.schemas", hasKey("StandardError")))
                // Criação documentada como 201, com o corpo de resposta
                .andExpect(jsonPath("$.paths['" + API + "/products'].post.responses['201'].content").exists())
                .andExpect(jsonPath("$.paths['" + API + "/products'].post.summary").exists())
                // Erros padrão acrescentados a cada operação
                .andExpect(jsonPath("$.paths['" + API + "/products/{id}'].get.responses['404'].content['application/json'].schema['$ref']")
                        .value("#/components/schemas/StandardError"))
                .andExpect(jsonPath("$.paths['" + API + "/products'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['" + API + "/products'].post.responses['401']").exists())
                // Idempotência documentada
                .andExpect(jsonPath("$.paths['" + API + "/movements'].post.parameters[?(@.name == 'Idempotency-Key')]").exists())
                .andExpect(jsonPath("$.paths['" + API + "/movements'].post.responses['422']").exists())
                // Login é público e documenta o 429
                .andExpect(jsonPath("$.paths['" + API + "/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['" + API + "/auth/login'].post.responses['429']").exists());
    }

    @Test
    void todosOsEndpointsTemResumo() throws Exception {
        String docs = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        Map<?, ?> paths = (Map<?, ?>) objectMapper.readValue(docs, Map.class).get("paths");

        paths.forEach((path, operations) -> ((Map<?, ?>) operations).forEach((method, operation) -> {
            Object summary = ((Map<?, ?>) operation).get("summary");
            org.assertj.core.api.Assertions.assertThat(summary)
                    .as("summary de %s %s", method, path)
                    .isNotNull();
        }));
    }
}
