package br.org.sesisenai.estoqueapi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

// Fica fora da classe principal para não quebrar os testes de fatia (@WebMvcTest),
// que sobem só a camada web, sem o JPA.
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
