package br.org.sesisenai.estoqueapi.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.org.sesisenai.estoqueapi.dto.UserResponseDTO;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController 
@RequestMapping("/api/users")
@Tag(name="Users", description="Gerenciamento dos usuários.")
@PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
public class UserController {
   final private UserService userService;

   public UserController(
      UserService userService
   ){
      this.userService = userService;
   }

   @GetMapping()
   public ResponseEntity<Page<UserResponseDTO>> search(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size
   ){
      Page<UserResponseDTO> users = userService.search(page, size).map(this::toResponseDTO);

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


   private UserResponseDTO toResponseDTO(User user){
      return new UserResponseDTO(
         user.getId(),
         user.getName(),
         user.getEmail(),
         user.getRole(),
         user.getCreatedAt(),
         user.getDeactivatedAt()
      );
   }
}
