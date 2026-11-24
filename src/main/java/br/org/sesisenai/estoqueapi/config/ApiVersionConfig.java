package br.org.sesisenai.estoqueapi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Versionamento pela URL: todos os controllers da aplicação ficam sob /api/v1.
// O prefixo é aplicado aqui, num lugar só; os controllers declaram apenas o recurso ("/products").
// Uma futura versão incompatível pode conviver com esta registrando outro prefixo (/api/v2).
@Configuration
public class ApiVersionConfig implements WebMvcConfigurer {

    public static final String API_V1 = "/api/v1";

    private static final String CONTROLLERS_PACKAGE = "br.org.sesisenai.estoqueapi.controller";

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(API_V1,
                HandlerTypePredicate.forAnnotation(RestController.class)
                        .and(HandlerTypePredicate.forBasePackage(CONTROLLERS_PACKAGE)));
    }
}
