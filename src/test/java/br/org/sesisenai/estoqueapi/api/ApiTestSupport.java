package br.org.sesisenai.estoqueapi.api;

import br.org.sesisenai.estoqueapi.config.JwtService;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Base dos testes de API: sobe a aplicação inteira (controllers, segurança, services, JPA)
// com banco H2 em memória e faz requisições HTTP reais pelo MockMvc, autenticadas por token Bearer.
// Cada teste cria os próprios dados com códigos únicos, então os testes não dependem uns dos outros.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTestSupport {

    static final String API = "/api/v1";

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;

    protected String managerToken;
    protected String operatorToken;

    @org.junit.jupiter.api.BeforeEach
    void createUsers() {
        managerToken = tokenFor(RoleUser.MANAGER);
        operatorToken = tokenFor(RoleUser.OPERATOR);
    }

    protected String tokenFor(RoleUser role) {
        User user = new User();
        user.setName("Teste " + role);
        user.setEmail(unique(role.name().toLowerCase()) + "@teste.local");
        user.setPasswordHash("nao-usado-nos-testes");
        user.setRole(role);
        userRepository.save(user);
        return jwtService.generateToken(user).token();
    }

    protected static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    protected static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    protected MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    protected static Long idOf(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    // ---------- Massa de dados ----------

    protected Long createManufacturer() throws Exception {
        Map<String, Object> body = Map.of("name", unique("Fabricante"), "contact", "contato@fabricante.local");
        return idOf(mockMvc.perform(withJson(as(managerToken, post(API + "/manufacturers")), body))
                .andExpect(status().isCreated()).andReturn());
    }

    protected Long createSupplier() throws Exception {
        Map<String, Object> body = Map.of("name", unique("Fornecedor"), "contact", "(47) 3333-0000");
        return idOf(mockMvc.perform(withJson(as(managerToken, post(API + "/suppliers")), body))
                .andExpect(status().isCreated()).andReturn());
    }

    protected Map<String, Object> productBody(String code, Long manufacturerId) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", "Pastilha " + code);
        body.put("description", "Pastilha de metal duro");
        body.put("code", code);
        body.put("unitOfMeasurement", "UN");
        body.put("unitCost", 25.5);
        body.put("minStockLevel", 0);
        body.put("manufacturerId", manufacturerId);
        return body;
    }

    protected Long createProduct() throws Exception {
        return idOf(mockMvc.perform(withJson(as(managerToken, post(API + "/products")), productBody(unique("P"), createManufacturer())))
                .andExpect(status().isCreated()).andReturn());
    }

    // Entrada de estoque pelo endpoint de movimentações (ajuste de inventário).
    protected void addStock(Long productId, int quantity) throws Exception {
        Map<String, Object> body = Map.of("productId", productId, "type", "IN",
                "motive", "INVENTORY_ADJUSTMENT", "quantity", quantity);
        mockMvc.perform(withJson(as(managerToken, post(API + "/movements")), body))
                .andExpect(status().isCreated());
    }
}
