package br.org.sesisenai.estoqueapi;

import br.org.sesisenai.estoqueapi.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class EstoqueapiApplication {

	public static void main(String[] args) {
		SpringApplication.run(EstoqueapiApplication.class, args);
	}



	@Bean
    CommandLineRunner updateAdminPassword(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		return args -> {
			userRepository.findByEmail("admin@email.com").ifPresent(admin -> {
				admin.setPasswordHash(passwordEncoder.encode("123456"));
				userRepository.save(admin);
				System.out.println(">>> Senha do admin atualizada com sucesso pelo Spring Security! <<<");
			});
		};
	}
}
