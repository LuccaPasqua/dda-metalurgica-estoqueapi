package br.org.sesisenai.estoqueapi.security;

import br.org.sesisenai.estoqueapi.config.JwtService;
import br.org.sesisenai.estoqueapi.config.SecurityConfig;
import br.org.sesisenai.estoqueapi.controller.AlertController;
import br.org.sesisenai.estoqueapi.controller.AuthController;
import br.org.sesisenai.estoqueapi.controller.ProductController;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import br.org.sesisenai.estoqueapi.service.AlertService;
import br.org.sesisenai.estoqueapi.service.AuthService;
import br.org.sesisenai.estoqueapi.service.PasswordResetService;
import br.org.sesisenai.estoqueapi.service.ProductService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testa a cadeia de segurança de verdade (filtro JWT, cookie, CSRF, CORS, @PreAuthorize e respostas de erro),
// com os serviços simulados.
@WebMvcTest(controllers = {ProductController.class, AlertController.class, AuthController.class})
@ActiveProfiles("test")
@Import({
        SecurityConfig.class,
        JwtService.class,
        AuthCookieService.class,
        JsonErrorWriter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class
})
class SecurityIntegrationTest {

    private static final String FRONTEND = "http://localhost:5173";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockBean private UserRepository userRepository;
    @MockBean private ProductService productService;
    @MockBean private AlertService alertService;
    @MockBean private AuthService authService;
    @MockBean private PasswordResetService passwordResetService;

    @Test
    void semSessaoRetorna401EmJson() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/v1/products"));
    }

    @Test
    void operadorComBearerListaPastilhas() throws Exception {
        String token = tokenFor(user(1L, "operador@dda.local", RoleUser.OPERATOR));
        when(productService.findAll(anyInt(), anyInt())).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/products").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void operadorNaoExcluiPastilhaNemVeAlertas() throws Exception {
        String token = tokenFor(user(1L, "operador@dda.local", RoleUser.OPERATOR));

        mockMvc.perform(delete("/api/v1/products/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/alerts").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(productService, alertService);
    }

    @Test
    void cookieSemCabecalhoAntiCsrfEhBloqueadoEmAcoesQueAlteramDados() throws Exception {
        String token = tokenFor(user(2L, "gestor@dda.local", RoleUser.MANAGER));

        mockMvc.perform(delete("/api/v1/products/1").cookie(new Cookie("dda_session", token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Requisição bloqueada"));

        verifyNoInteractions(productService);
    }

    @Test
    void cookieComCabecalhoAntiCsrfFunciona() throws Exception {
        String token = tokenFor(user(2L, "gestor@dda.local", RoleUser.MANAGER));

        mockMvc.perform(delete("/api/v1/products/1")
                        .cookie(new Cookie("dda_session", token))
                        .header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isNoContent());

        verify(productService).delete(1L);
    }

    @Test
    void cookieInvalidoRetorna401ELimpaOCookie() throws Exception {
        mockMvc.perform(get("/api/v1/products").cookie(new Cookie("dda_session", "token-invalido")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    void tokenEmitidoAntesDaTrocaDeSenhaNaoValeMais() throws Exception {
        User manager = user(2L, "gestor@dda.local", RoleUser.MANAGER);
        String token = tokenFor(manager);
        manager.setPasswordChangedAt(LocalDateTime.now().plusMinutes(1));

        mockMvc.perform(get("/api/v1/products").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioDesativadoNaoAutentica() throws Exception {
        User operator = user(1L, "operador@dda.local", RoleUser.OPERATOR);
        String token = tokenFor(operator);
        operator.setDeactivatedAt(LocalDateTime.now());

        mockMvc.perform(get("/api/v1/products").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meDevolveOUsuarioDaSessaoPeloCookie() throws Exception {
        String token = tokenFor(user(2L, "gestor@dda.local", RoleUser.MANAGER));

        mockMvc.perform(get("/api/v1/auth/me").cookie(new Cookie("dda_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("gestor@dda.local"))
                .andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void loginDefineCookieHttpOnlyESemTokenNoCorpo() throws Exception {
        User admin = user(3L, "admin@dda.local", RoleUser.ADMIN);
        when(authService.login(eq("admin@dda.local"), eq("123456"), anyString()))
                .thenReturn(new AuthService.AuthSession(admin, jwtService.generateToken(admin)));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\" admin@dda.local \",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Set-Cookie", allOf(
                        containsString("dda_session="),
                        containsString("HttpOnly"),
                        containsString("SameSite=Strict"),
                        containsString("Path=/api"))))
                .andExpect(jsonPath("$.user.email").value("admin@dda.local"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void preflightDoFrontendEhPermitidoComCredenciais() throws Exception {
        mockMvc.perform(options("/api/v1/products/1")
                        .header("Origin", FRONTEND)
                        .header("Access-Control-Request-Method", "DELETE")
                        .header("Access-Control-Request-Headers", "x-requested-with"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Access-Control-Allow-Headers", containsString("x-requested-with")));
    }

    @Test
    void preflightDeOutraOrigemEhNegado() throws Exception {
        mockMvc.perform(options("/api/v1/products")
                        .header("Origin", "http://site-malicioso.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().string("Access-Control-Allow-Origin", not(containsString("malicioso"))));
    }

    @Test
    void rotaInexistenteRetorna404EmJsonEmVezDe500() throws Exception {
        String token = tokenFor(user(2L, "gestor@dda.local", RoleUser.MANAGER));

        mockMvc.perform(get("/api/nao-existe").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private String tokenFor(User user) {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        return jwtService.generateToken(user).token();
    }

    private static User user(Long id, String email, RoleUser role) {
        User user = new User();
        user.setId(id);
        user.setName("Usuário de teste");
        user.setEmail(email);
        user.setRole(role);
        return user;
    }
}
