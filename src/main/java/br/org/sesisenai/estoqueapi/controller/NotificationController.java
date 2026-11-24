package br.org.sesisenai.estoqueapi.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.org.sesisenai.estoqueapi.dto.NotificationResponseDTO;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/notifications")
@Tag(name = "Notificações", description = "Notificações do usuário logado.")
public class NotificationController {
   private final NotificationService notificationService;

   public NotificationController(
      NotificationService notificationService
   ){
      this.notificationService = notificationService;
   }

   @GetMapping
   @Operation(summary = "Lista as notificações do usuário logado")
   @ApiResponse(responseCode = "200", description = "Notificações do usuário.")
   public ResponseEntity<List<NotificationResponseDTO>> findAll(
      @AuthenticationPrincipal User loggedUser
   ){
      List<NotificationResponseDTO> responseList = notificationService.findAllFromUser(loggedUser).stream()
         .map(NotificationResponseDTO::from)
         .toList();

      return ResponseEntity.ok(responseList);
   }

   @GetMapping("/unread-count")
   @Operation(summary = "Quantidade de notificações não lidas")
   @ApiResponse(responseCode = "200", description = "Total de não lidas.")
   public long countUnreadNotifications(
      @AuthenticationPrincipal  User loggedUser
   ){
      return notificationService.countUnreadable(loggedUser);
   }

   @PatchMapping("/{id}/read")
   @Operation(summary = "Marca uma notificação como lida")
   @ApiResponse(responseCode = "204", description = "Notificação marcada como lida.")
   public ResponseEntity<Void> markAsRead(
      @AuthenticationPrincipal User loggedUser,
      @PathVariable Long id
   ){
      notificationService.markAsRead(id, loggedUser);
      return ResponseEntity.noContent().build();
   }

   @PatchMapping("/read-all")
   @Operation(summary = "Marca todas as notificações como lidas")
   @ApiResponse(responseCode = "204", description = "Notificações marcadas como lidas.")
   public ResponseEntity<Void> markAllAsRead(
      @AuthenticationPrincipal User loggedUser
   ){
      notificationService.markAllAsRead(loggedUser);
      return ResponseEntity.noContent().build();
   }
}
