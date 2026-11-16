package br.org.sesisenai.estoqueapi;

import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;



@SpringBootApplication        
@EnableJpaAuditing
public class EstoqueapiApplication {

	public static void main(String[] args) {
		SpringApplication.run(EstoqueapiApplication.class, args);
	}



//	@Bean
//	@Profile("local")
//    CommandLineRunner updateAdminPassword(UserRepository userRepository, PasswordEncoder passwordEncoder) {
//		return args -> {
//			userRepository.findByEmail("admin@email.com").ifPresent(admin -> {
//				admin.setPasswordHash(passwordEncoder.encode("123456"));
//				userRepository.save(admin);
//				System.out.println(">>> Senha do admin atualizada com sucesso pelo Spring Security! <<<");
//			});
//		};
//	}
	
	@Bean
	CommandLineRunner createAdminUser(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${app.admin.email}") String email,
			@Value("${app.admin.password}") String password
	){
		return args -> {
			if(
					!StringUtils.hasText(email) ||
							!StringUtils.hasText(password)
			){
				System.out.println("Admin não criado: ADMIN_EMAIL/ADMIN_PASSWORD não configurados");
			} else if (userRepository.existsByEmail(email)) {
//				System.out.println("Email já foi criado!");
			} else {
				User user = new User();
				user.setName("Administrador");
				user.setEmail(email);
				user.setPasswordHash(passwordEncoder.encode(password));
				user.setRole(RoleUser.ADMIN);
				userRepository.save(user);

				System.out.println("Usuário administrador foi criado com o email:3 "+ email);
			}
		};
	}
}
