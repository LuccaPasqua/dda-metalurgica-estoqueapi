package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.exception.BusinessRuleException;

import br.org.sesisenai.estoqueapi.entity.PasswordResetToken;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.PasswordResetTokenRepository;
import br.org.sesisenai.estoqueapi.util.TokenUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Recuperação de senha sem e-mail: o gestor/admin gera um link de uso único e repassa ao usuário
// (mesma lógica do convite). Ao redefinir, as sessões antigas do usuário deixam de valer.
@Service
public class PasswordResetService {

    private static final int VALIDITY_HOURS = 24;

    private final PasswordResetTokenRepository tokenRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final String frontendUrl;

    public PasswordResetService(
            PasswordResetTokenRepository tokenRepository,
            UserService userService,
            PasswordEncoder passwordEncoder,
            @Value("${app.frontend.url}") String frontendUrl
    ) {
        this.tokenRepository = tokenRepository;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public ResetLink create(Long userId, User loggedUser) {
        User target = userService.findById(userId);
        userService.assertCanManage(target, loggedUser);

        if (target.getDeactivatedAt() != null) {
            throw new BusinessRuleException("Reative o usuário antes de redefinir a senha.");
        }

        // Um link novo invalida os anteriores que ainda não foram usados.
        LocalDateTime now = LocalDateTime.now();
        tokenRepository.findByUserIdAndUsedAtIsNull(userId)
                .forEach(previous -> previous.setUsedAt(now));

        String rawToken = TokenUtils.generateUrlSafeToken();

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(target);
        token.setCreatedBy(loggedUser);
        token.setTokenHash(TokenUtils.sha256(rawToken));
        token.setExpiresAt(now.plusHours(VALIDITY_HOURS));
        tokenRepository.save(token);

        return new ResetLink(frontendUrl + "/redefinir-senha?token=" + rawToken, token.getExpiresAt());
    }

    @Transactional(readOnly = true)
    public PasswordResetToken validate(String rawToken) {
        PasswordResetToken token = tokenRepository.findByTokenHash(TokenUtils.sha256(rawToken))
                .orElseThrow(() -> new ResourceNotFoundException("Link de redefinição inválido."));

        if (token.getUsedAt() != null) {
            throw new BusinessRuleException("Este link de redefinição já foi utilizado ou substituído por outro.");
        }
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Este link de redefinição expirou. Peça um novo ao seu gestor.");
        }
        if (token.getUser().getDeactivatedAt() != null) {
            throw new BusinessRuleException("Este usuário está desativado.");
        }
        return token;
    }

    @Transactional
    public void reset(String rawToken, String newPassword) {
        PasswordResetToken token = validate(rawToken);
        LocalDateTime now = LocalDateTime.now();

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(now);

        token.setUsedAt(now);
    }

    public record ResetLink(String link, LocalDateTime expiresAt) {
    }
}
