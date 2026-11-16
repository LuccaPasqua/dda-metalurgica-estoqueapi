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
import br.org.sesisenai.estoqueapi.entity.Notification;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController 
@RequestMapping("/api/notifications")
@Tag(name="Notifications", description="Gerenciamento das notificações.")
public class NotificationController {
   private NotificationService notificationService;

   public NotificationController(
      NotificationService notificationService
   ){
      this.notificationService = notificationService;
   }

   @GetMapping
   public ResponseEntity<List<NotificationResponseDTO>> findAll(
      @AuthenticationPrincipal User loggedUser
   ){
      List<Notification> notifications = notificationService.findAllFromUser(loggedUser);

      List<NotificationResponseDTO> responseList = notifications.stream()
         .map(this::toResponseDTO)
         .toList();

      return ResponseEntity.ok(responseList);
   }

   @GetMapping("/unread-count")
   public long countUnreadNotifications(
      @AuthenticationPrincipal  User loggedUser
   ){
      return notificationService.countUnreadable(loggedUser);
   }

   @PatchMapping("/{id}/read")
   public ResponseEntity<Void> markAsRead(
      @AuthenticationPrincipal User loggedUser,
      @PathVariable Long id
   ){
      notificationService.markAsRead(id, loggedUser);
      return ResponseEntity.noContent().build();
   }

   private NotificationResponseDTO toResponseDTO(Notification n){
      return new NotificationResponseDTO(
         n.getId(),
         n.getAlert().getId(),
         n.getAlert().getProduct().getId(),
         n.getAlert().getProduct().getName(),
         n.getAlert().getQuantityAtTrigger(),
         n.getAlert().getMinStockLevelAtTrigger(),
         n.getRead(),
         n.getSentAt()
      );
   }
}
