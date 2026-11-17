package br.org.sesisenai.estoqueapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

import java.time.ZoneId;
import java.util.TimeZone;

// Sem o UserDetailsService padrão: a autenticação é feita só pelo JWT (SecurityFilter),
// então o usuário em memória com senha gerada que o Spring Boot criaria não tem uso.
// A criação do primeiro admin fica em config/AdminUserInitializer.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class EstoqueapiApplication {

	public static void main(String[] args) {
		// As datas são LocalDateTime (sem fuso): fixar o fuso da JVM garante que "agora" e "hoje"
		// sejam os da fábrica, mesmo num servidor ou contêiner configurado em UTC.
		String timeZone = System.getenv().getOrDefault("APP_TIMEZONE", "America/Sao_Paulo");
		TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of(timeZone)));

		SpringApplication.run(EstoqueapiApplication.class, args);
	}
}
