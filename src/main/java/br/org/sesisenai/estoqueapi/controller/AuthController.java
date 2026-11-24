package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.config.JwtService;
import br.org.sesisenai.estoqueapi.dto.*;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.security.AuthCookieService;
import br.org.sesisenai.estoqueapi.service.AuthService;
import br.org.sesisenai.estoqueapi.service.PasswordResetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Login, sessão, convites e redefinição de senha.")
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
    @ApiResponse(responseCode = "200", description = "Login efetuado; cookie de sessão definido.")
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
    @ApiResponse(responseCode = "200", description = "Token emitido.")
    public ResponseEntity<LoginResponseDTO> token(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletRequest request
    ) {
        JwtService.IssuedToken token = authService.login(dto.email(), dto.password(), request.getRemoteAddr()).token();

        return ResponseEntity.ok(new LoginResponseDTO(token.token(), token.expiresAt()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Encerra a sessão do navegador (remove o cookie)")
    @ApiResponse(responseCode = "204", description = "Sessão encerrada.")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieService.clear().toString())
                .build();
    }

    @GetMapping("/me")
    @Operation(summary = "Usuário da sessão atual")
    @ApiResponse(responseCode = "200", description = "Dados do usuário logado.")
    public ResponseEntity<UserResponseDTO> me(@AuthenticationPrincipal User loggedUser) {
        return ResponseEntity.ok(UserResponseDTO.from(loggedUser));
    }

    @GetMapping("/invite/validate")
    @Operation(summary = "Valida o token de um convite antes do cadastro")
    @ApiResponse(responseCode = "200", description = "Convite válido.")
    public ResponseEntity<InviteInfoResponseDTO> validateInvite(@RequestParam String token) {
        return ResponseEntity.ok(InviteInfoResponseDTO.from(authService.validateInvite(token)));
    }

    @PostMapping("/invite/accept")
    @Operation(summary = "Cria o usuário a partir de um convite válido")
    @ApiResponse(responseCode = "201", description = "Usuário criado.")
    public ResponseEntity<Void> acceptInvite(@Valid @RequestBody AuthRegisterViaInviteRequestDTO dto) {
        authService.registerViaInvite(dto.token(), dto.name(), dto.password());

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/change-password")
    @Operation(summary = "Troca a própria senha; as outras sessões do usuário deixam de valer")
    @ApiResponse(responseCode = "204", description = "Senha alterada; cookie desta sessão renovado.")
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
    @Operation(summary = "Valida o token de redefinição de senha")
    @ApiResponse(responseCode = "200", description = "Link válido.")
    public ResponseEntity<PasswordResetInfoResponseDTO> validatePasswordReset(@RequestParam String token) {
        return ResponseEntity.ok(PasswordResetInfoResponseDTO.from(passwordResetService.validate(token)));
    }

    @PostMapping("/password-reset")
    @Operation(summary = "Define a nova senha a partir de um link de redefinição")
    @ApiResponse(responseCode = "204", description = "Senha redefinida.")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody PasswordResetRequestDTO dto) {
        passwordResetService.reset(dto.token(), dto.newPassword());
        return ResponseEntity.noContent().build();
    }
}
