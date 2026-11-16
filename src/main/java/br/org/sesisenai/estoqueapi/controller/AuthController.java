package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.*;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/auth")
@Tag(name="Auth", description="Gerenciamento das autenticações.")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO dto) {
        String jwtToken = authService.login(dto.email(), dto.password());

        return ResponseEntity.ok(new LoginResponseDTO(jwtToken));
    }

    @PostMapping("/invite/accept")
    public ResponseEntity<Void> acceptInvite(@Valid @RequestBody AuthRegisterViaInviteRequestDTO dto) {
        authService.registerViaInvite(dto.token(), dto.name(), dto.password());

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/change-password")
    public ResponseEntity<Void> changePassword(
        @AuthenticationPrincipal User loggedUser,
        @Valid @RequestBody ChangePasswordRequestDTO dto
    ){
        authService.changePassword(loggedUser, dto.currentPassword(), dto.newPassword());
        return ResponseEntity.noContent().build();
    }

//    private ProductResponseDTO toResponseDTO(User user) {
//        return new ProductResponseDTO(
//                user.getId(),
//                user.getName(),
//                user.getEmail(),
//                user.getRole(),
//                user.getPasswordHash(),
//                user.getCreatedAt()
//        );
//    }

}

