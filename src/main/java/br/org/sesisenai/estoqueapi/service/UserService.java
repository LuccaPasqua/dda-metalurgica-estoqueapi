package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.exception.BusinessRuleException;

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

@Service
public class UserService {

   private final UserRepository userRepository;

   public UserService(
      UserRepository userRepository
   ){
      this.userRepository = userRepository;
   }

   @Transactional(readOnly = true)
   public Page<User> search(String term, int page, int size){
      size = Math.min(100, Math.max(1, size));
      Pageable pageable = PageRequest.of(Math.max(0, page), size, Sort.by("name"));

      if(term == null || term.isBlank()){
         return userRepository.findAll(pageable);
      }
      return userRepository.search(term.trim(), pageable);
   }

   @Transactional(readOnly = true)
   public User findById(Long id){
      return userRepository.findById(id)
         .orElseThrow(() -> new ResourceNotFoundException("Não foi possível encontrar um usuário com id: "+ id));
   }

   @Transactional
   public void deactivate(Long id, User loggedUser){
      User user = findById(id);
      assertCanManage(user, loggedUser);

      if(user.getDeactivatedAt() != null){
         throw new BusinessRuleException("Este usuário já está desativado.");
      }

      user.setDeactivatedAt(LocalDateTime.now());
   }

   @Transactional
   public void reactivate(Long id, User loggedUser){
      User user = findById(id);
      assertCanManage(user, loggedUser);

      if(user.getDeactivatedAt() == null){
         throw new BusinessRuleException("Este usuário já está ativo.");
      }

      user.setDeactivatedAt(null);
   }

   // Regra única de hierarquia, usada para desativar, reativar e gerar link de redefinição de senha:
   // ninguém gerencia a si mesmo nem um ADMIN; gestor gerencia operadores; admin gerencia operadores e gestores.
   public void assertCanManage(User target, User loggedUser){
      if(target.getId().equals(loggedUser.getId())){
         throw new IllegalArgumentException("Você não pode executar esta ação no seu próprio usuário.");
      }

      boolean allowed = switch(target.getRole()){
         case OPERATOR -> true;
         case MANAGER -> loggedUser.getRole() == RoleUser.ADMIN;
         case ADMIN -> false;
      };

      if(!allowed){
         throw new AccessDeniedException("Você não tem permissão para gerenciar este usuário.");
      }
   }
}
