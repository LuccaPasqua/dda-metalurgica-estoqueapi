package br.org.sesisenai.estoqueapi.config;


import br.org.sesisenai.estoqueapi.exception.StandardError;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

import static br.org.sesisenai.estoqueapi.config.ApiVersionConfig.API_V1;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME = "bearerAuth";
    private static final String ERROR_SCHEMA = "StandardError";

    // Endpoints que não exigem login (mesma lista liberada no SecurityConfig).
    private static final Set<String> PUBLIC_PATHS = Set.of(
            API_V1 + "/auth/login",
            API_V1 + "/auth/token",
            API_V1 + "/auth/logout",
            API_V1 + "/auth/invite/validate",
            API_V1 + "/auth/invite/accept",
            API_V1 + "/auth/password-reset",
            API_V1 + "/auth/password-reset/validate"
    );

    private static final Set<String> LOGIN_PATHS = Set.of(API_V1 + "/auth/login", API_V1 + "/auth/token");

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de Gestão de Estoque - DDA Metalurgica")
                        .description("""
                                Sistema de Controle de Estoque, Movimentações, Compras e Alertas.

                                - **Versão:** todas as rotas ficam sob `/api/v1`.
                                - **Autenticação:** faça login em `POST /api/v1/auth/token` e use o token no botão *Authorize*.
                                - **Erros:** sempre no formato `StandardError` (timestamp, status, error, message, path).
                                - **Idempotência:** `POST /movements`, `POST /purchase-requests` e `POST /purchase-requests/batch` \
                                aceitam o cabeçalho `Idempotency-Key`; reenviar a mesma chave devolve a resposta original sem repetir a operação.
                                """)
                        .version("v1")
                        .contact(new Contact()
                                .name("Suporte da Aplicação")
                                .email("lucca_pasqua@estudante.sesisenai.org.br")))

                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME,
                            new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Insira o token JWT sem o prefixo 'Bearer' ")));
    }

    // As respostas de erro são iguais em toda a API (GlobalExceptionHandler + Spring Security),
    // então são documentadas aqui, num lugar só, em vez de repetidas em cada endpoint.
    // Respostas declaradas no próprio endpoint (@ApiResponse) têm prioridade.
    @Bean
    public OpenApiCustomizer standardErrorResponses() {
        return openApi -> {
            Schema<?> errorSchema = ModelConverters.getInstance()
                    .resolveAsResolvedSchema(new AnnotatedType(StandardError.class)).schema;
            openApi.getComponents().addSchemas(ERROR_SCHEMA, errorSchema);

            openApi.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                ApiResponses responses = operation.getResponses();
                boolean publicEndpoint = PUBLIC_PATHS.contains(path);
                boolean changesData = method != PathItem.HttpMethod.GET;
                boolean hasInput = operation.getRequestBody() != null
                        || (operation.getParameters() != null && !operation.getParameters().isEmpty());

                if (publicEndpoint) {
                    operation.setSecurity(List.of());
                }
                if (hasInput) {
                    addError(responses, "400", "Dados inválidos: campo obrigatório ausente, formato incorreto ou JSON malformado.");
                }
                if (!publicEndpoint) {
                    addError(responses, "401", "Sem sessão válida (token ausente, expirado ou inválido).");
                    addError(responses, "403", "O perfil do usuário não tem permissão para esta operação.");
                }
                if (path.contains("{")) {
                    addError(responses, "404", "Recurso não encontrado.");
                }
                if (changesData && !LOGIN_PATHS.contains(path) && !path.endsWith("/logout")) {
                    addError(responses, "409", "A operação conflita com o estado atual dos dados (regra de negócio, registro duplicado ou em uso, alteração simultânea).");
                }
                if (hasIdempotencyKey(operation.getParameters())) {
                    addError(responses, "422", "A Idempotency-Key já foi usada com outro corpo ou em outro endpoint.");
                }
                if (LOGIN_PATHS.contains(path)) {
                    addError(responses, "429", "Muitas tentativas de login; aguarde o tempo indicado no cabeçalho Retry-After.");
                }
                addError(responses, "500", "Erro inesperado no servidor.");
            }));
        };
    }

    private static boolean hasIdempotencyKey(List<Parameter> parameters) {
        return parameters != null && parameters.stream()
                .anyMatch(p -> "header".equals(p.getIn()) && "Idempotency-Key".equalsIgnoreCase(p.getName()));
    }

    private static void addError(ApiResponses responses, String code, String description) {
        if (responses.containsKey(code)) {
            return;
        }
        responses.addApiResponse(code, new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + ERROR_SCHEMA)))));
    }
}
