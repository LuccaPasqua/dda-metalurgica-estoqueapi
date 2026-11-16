package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.config.JwtService;
import br.org.sesisenai.estoqueapi.dto.*;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.security.AuthCookieService;
import br.org.sesisenai.estoqueapi.service.AuthService;
import br.org.sesisenai.estoqueapi.service.PasswordResetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name="Auth", description="Gerenciamento das autenticações.")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final AuthCookieService cookieService;

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService,
            AuthCookieService cookieService
    ) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.cookieService = cookieService;
    }

    @PostMapping("/login")
    @Operation(summary = "Login do navegador: a sessão fica num cookie HttpOnly")
    public ResponseEntity<AuthSessionResponseDTO> login(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletRequest request
    ) {
        AuthService.AuthSession session = authService.login(dto.email(), dto.password(), request.getRemoteAddr());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieService.create(session.token().token()).toString())
                .body(new AuthSessionResponseDTO(
                        UserResponseDTO.from(session.user()),
                        session.token().expiresAt()
                ));
    }

    @PostMapping("/token")
    @Operation(summary = "Token JWT no corpo, para Swagger e integrações (use no header Authorization: Bearer)")
    public ResponseEntity<LoginResponseDTO> token(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletRequest request
    ) {
        JwtService.IssuedToken token = authService.login(dto.email(), dto.password(), request.getRemoteAddr()).token();

        return ResponseEntity.ok(new LoginResponseDTO(token.token(), token.expiresAt()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Encerra a sessão do navegador (remove o cookie)")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieService.clear().toString())
                .build();
    }

    @GetMapping("/me")
    @Operation(summary = "Usuário da sessão atual")
    public ResponseEntity<UserResponseDTO> me(@AuthenticationPrincipal User loggedUser) {
        return ResponseEntity.ok(UserResponseDTO.from(loggedUser));
    }

    @GetMapping("/invite/validate")
    public ResponseEntity<InviteInfoResponseDTO> validateInvite(@RequestParam String token) {
        return ResponseEntity.ok(InviteInfoResponseDTO.from(authService.validateInvite(token)));
    }

    @PostMapping("/invite/accept")
    public ResponseEntity<Void> acceptInvite(@Valid @RequestBody AuthRegisterViaInviteRequestDTO dto) {
        authService.registerViaInvite(dto.token(), dto.name(), dto.password());

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/change-password")
    @Operation(summary = "Troca a própria senha; as outras sessões do usuário deixam de valer")
    public ResponseEntity<Void> changePassword(
        @AuthenticationPrincipal User loggedUser,
        @Valid @RequestBody ChangePasswordRequestDTO dto
    ){
        JwtService.IssuedToken newToken = authService.changePassword(loggedUser, dto.currentPassword(), dto.newPassword());

        // Renova o cookie desta sessão para o usuário continuar logado aqui.
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieService.create(newToken.token()).toString())
                .build();
    }

    @GetMapping("/password-reset/validate")
    public ResponseEntity<PasswordResetInfoResponseDTO> validatePasswordReset(@RequestParam String token) {
        return ResponseEntity.ok(PasswordResetInfoResponseDTO.from(passwordResetService.validate(token)));
    }

    @PostMapping("/password-reset")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody PasswordResetRequestDTO dto) {
        passwordResetService.reset(dto.token(), dto.newPassword());
        return ResponseEntity.noContent().build();
    }
}
