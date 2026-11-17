package br.org.sesisenai.estoqueapi.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.org.sesisenai.estoqueapi.entity.Notification;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.NotificationRepository;

@Service 
public class NotificationService {
   private final NotificationRepository notificationRepository;

   public NotificationService(
      NotificationRepository notificationRepository
   ){
      this.notificationRepository = notificationRepository;
   }

   @Transactional(readOnly = true)
   public List<Notification> findAllFromUser(User user){
      return notificationRepository.findByUserIdOrderBySentAtDesc(user.getId());
   }

   @Transactional(readOnly = true)
   public long countUnreadable(User user){
      return notificationRepository.countByUserIdAndReadFalse(user.getId());
   }

   @Transactional 
   public Notification markAsRead(Long id, User loggedUser){
      Notification notification = notificationRepository.findById(id)
         .orElseThrow(() -> new ResourceNotFoundException("Notificação não encontrada com o id: "+ id));

      if(!notification.getUser().getId().equals(loggedUser.getId())){
         throw new AccessDeniedException("Não é possível editar uma notificação de outro usuário.");
      }

      notification.setRead(true);
      notificationRepository.save(notification);

      return notification;
   }

   @Transactional
   public int markAllAsRead(User loggedUser){
      return notificationRepository.markAllAsReadByUserId(loggedUser.getId());
   }
}
