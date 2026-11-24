package br.org.sesisenai.estoqueapi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Habilita tarefas agendadas (@Scheduled), como a limpeza das chaves de idempotência expiradas.
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
