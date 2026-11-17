package br.org.sesisenai.estoqueapi.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.org.sesisenai.estoqueapi.dto.PasswordResetLinkResponseDTO;
import br.org.sesisenai.estoqueapi.dto.UserResponseDTO;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.service.PasswordResetService;
import br.org.sesisenai.estoqueapi.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/users")
@Tag(name="Users", description="Gerenciamento dos usuários.")
@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
public class UserController {
   private final UserService userService;
   private final PasswordResetService passwordResetService;

   public UserController(
      UserService userService,
      PasswordResetService passwordResetService
   ){
      this.userService = userService;
      this.passwordResetService = passwordResetService;
   }

   @GetMapping
   @Operation(summary = "Lista usuários (busca opcional por nome ou e-mail)")
   public ResponseEntity<Page<UserResponseDTO>> search(
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size
   ){
      Page<UserResponseDTO> users = userService.search(q, page, size).map(UserResponseDTO::from);

      return ResponseEntity.ok(users);
   }

   @PatchMapping("/{id}/deactivate")
   public ResponseEntity<Void> deactivate(
      @PathVariable Long id,
      @AuthenticationPrincipal User loggedUser
   ){
      userService.deactivate(id, loggedUser);
      return ResponseEntity.noContent().build();
   }

   @PatchMapping("/{id}/reactivate")
   public ResponseEntity<Void> reactivate(
      @PathVariable Long id,
      @AuthenticationPrincipal User loggedUser
   ){
      userService.reactivate(id, loggedUser);
      return ResponseEntity.noContent().build();
   }

   @PostMapping("/{id}/password-reset")
   @Operation(summary = "Gera um link de redefinição de senha (uso único, 24 h) para repassar ao usuário")
   public ResponseEntity<PasswordResetLinkResponseDTO> createPasswordReset(
      @PathVariable Long id,
      @AuthenticationPrincipal User loggedUser
   ){
      PasswordResetService.ResetLink link = passwordResetService.create(id, loggedUser);
      return ResponseEntity.ok(new PasswordResetLinkResponseDTO(link.link(), link.expiresAt()));
   }
}
