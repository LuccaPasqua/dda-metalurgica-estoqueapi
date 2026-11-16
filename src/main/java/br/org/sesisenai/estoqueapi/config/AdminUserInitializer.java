package br.org.sesisenai.estoqueapi.config;

import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import br.org.sesisenai.estoqueapi.util.EmailUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

// Cria o primeiro administrador a partir de ADMIN_EMAIL/ADMIN_PASSWORD, só se ele ainda não existir.
// Nunca sobrescreve a senha de um admin já cadastrado. Roda antes dos outros inicializadores
// (o DemoDataSeeder depende de existir um administrador).
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AdminUserInitializer implements CommandLineRunner {

	private static final Logger logger = LoggerFactory.getLogger(AdminUserInitializer.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String email;
	private final String password;

	public AdminUserInitializer(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${app.admin.email:}") String email,
			@Value("${app.admin.password:}") String password
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.email = email;
		this.password = password;
	}

	@Override
	public void run(String... args) {
		if(!StringUtils.hasText(email) || !StringUtils.hasText(password)){
			logger.info("Admin inicial não criado: ADMIN_EMAIL/ADMIN_PASSWORD não configurados.");
			return;
		}

		String normalizedEmail = EmailUtils.normalize(email);
		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			return;
		}

		User user = new User();
		user.setName("Administrador");
		user.setEmail(normalizedEmail);
		user.setPasswordHash(passwordEncoder.encode(password));
		user.setRole(RoleUser.ADMIN);
		userRepository.save(user);

		logger.info("Usuário administrador criado com o e-mail: {}", normalizedEmail);
	}
}
