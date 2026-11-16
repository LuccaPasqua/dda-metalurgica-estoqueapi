package br.org.sesisenai.estoqueapi.service;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.UserRepository;

// GET Listar todos os usuários /user

@Service 
public class UserService {

   private UserRepository userRepository;

   public UserService(
      UserRepository userRepository
   ){
      this.userRepository = userRepository;
   }

   @Transactional(readOnly = true)
   public Page<User> search(int page, int size){
      size = Math.min(100, size);
      Pageable pageable = PageRequest.of(page, size, Sort.by("name"));

      return userRepository.findAll(pageable);
   }

   @Transactional 
   public void deactivate(Long id, User loggedUser){
      User user = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Não foi possível encontrar um usuário com id: "+ id));

      if(user.getId().equals(loggedUser.getId())){
         throw new IllegalArgumentException("Você não pode desativar a si mesmo.");
      }

      if(user.getDeactivatedAt() != null){
         throw new IllegalArgumentException("Este usuário já está desativado.");
      }

      boolean allowed = switch(user.getRole()){
         case OPERATOR -> true;
         case MANAGER -> loggedUser.getRole() == RoleUser.ADMIN;
         case ADMIN -> false;
      };

      if(!allowed){
         throw new AccessDeniedException("Você não tem permissão para desativar este usuário.");
      }


      user.setDeactivatedAt(LocalDateTime.now());
   }
}
