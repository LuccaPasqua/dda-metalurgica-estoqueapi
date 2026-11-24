package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.exception.BusinessRuleException;

import br.org.sesisenai.estoqueapi.config.JwtService;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.entity.UserInvite;
import br.org.sesisenai.estoqueapi.enums.StatusInviteRequest;
import br.org.sesisenai.estoqueapi.exception.InvalidCredentialsException;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.UserInviteRepository;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import br.org.sesisenai.estoqueapi.security.LoginAttemptService;
import br.org.sesisenai.estoqueapi.util.EmailUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserInviteRepository userInviteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    // Hash usado quando o e-mail não existe: o bcrypt roda do mesmo jeito, então o tempo de
    // resposta não denuncia se o e-mail está cadastrado.
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            UserInviteRepository userInviteRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginAttemptService loginAttemptService
    ) {
        this.userRepository = userRepository;
        this.userInviteRepository = userInviteRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
        this.dummyPasswordHash = passwordEncoder.encode("senha-ficticia-para-tempo-constante");
    }

    @Transactional(readOnly = true)
    public AuthSession login(String email, String rawPassword, String clientIp) {
        String normalizedEmail = EmailUtils.normalize(email);
        String attemptKey = normalizedEmail + "|" + clientIp;

        loginAttemptService.checkAllowed(attemptKey);

        Optional<User> user = userRepository.findByEmailIgnoreCase(normalizedEmail);
        String passwordHash = user.map(User::getPasswordHash).orElse(dummyPasswordHash);
        boolean passwordMatches = passwordEncoder.matches(rawPassword, passwordHash);

        if (user.isEmpty() || !passwordMatches || user.get().getDeactivatedAt() != null) {
            loginAttemptService.recordFailure(attemptKey);
            throw new InvalidCredentialsException();
        }

        loginAttemptService.recordSuccess(attemptKey);
        return new AuthSession(user.get(), jwtService.generateToken(user.get()));
    }

    // Usado pela tela pública de aceite: mostra para quem é o convite antes de pedir a senha.
    @Transactional(readOnly = true)
    public UserInvite validateInvite(String token) {
        UserInvite invite = userInviteRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Convite inválido ou inexistente."));

        if (invite.getStatus() != StatusInviteRequest.PENDING) {
            throw new BusinessRuleException("Este convite já foi utilizado ou cancelado.");
        }
        if (invite.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Este convite expirou. Peça um novo convite ao administrador.");
        }
        return invite;
    }

    @Transactional
    public User registerViaInvite(String token, String name, String rawPassword) {
        UserInvite invite = validateInvite(token);
        String email = EmailUtils.normalize(invite.getEmail());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("Já existe um usuário cadastrado com o e-mail: " + email);
        }

        User newUser = new User();
        newUser.setEmail(email);
        newUser.setName(name.trim());
        newUser.setRole(invite.getRole());
        newUser.setPasswordHash(passwordEncoder.encode(rawPassword));

        invite.setStatus(StatusInviteRequest.ACCEPTED);
        userInviteRepository.save(invite);

        return userRepository.save(newUser);
    }

    // Devolve um token novo: o antigo deixa de valer porque é anterior à troca de senha.
    @Transactional
    public JwtService.IssuedToken changePassword(User loggedUser, String currentPassword, String newPassword) {
        User user = userRepository.findById(loggedUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Senha atual incorreta.");
        }

        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("A nova senha deve ser diferente da atual.");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(LocalDateTime.now());
        userRepository.save(user);

        return jwtService.generateToken(user);
    }

    public record AuthSession(User user, JwtService.IssuedToken token) {
    }
}
