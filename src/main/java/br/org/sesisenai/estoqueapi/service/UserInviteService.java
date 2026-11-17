package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.exception.BusinessRuleException;

import br.org.sesisenai.estoqueapi.dto.UserInviteRequestDTO;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.entity.UserInvite;
import br.org.sesisenai.estoqueapi.enums.StatusInviteRequest;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.UserInviteRepository;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import br.org.sesisenai.estoqueapi.util.EmailUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class UserInviteService {

    private static final int VALIDITY_DAYS = 7;

    private final UserInviteRepository userInviteRepository;
    private final UserRepository userRepository;

    public UserInviteService(
         UserInviteRepository userInviteRepository,
         UserRepository userRepository
    ) {
        this.userInviteRepository = userInviteRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<UserInvite> findAll(){
       return userInviteRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public UserInvite findById(Long id){
        return userInviteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Não existe nenhum convite com ID: "+ id));
    }

    @Transactional
    public void revoke(Long id){
        UserInvite userInvite = userInviteRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Não existe nenhum convite com ID: "+ id));

        if(!userInvite.getStatus().equals(StatusInviteRequest.PENDING)){
            throw new BusinessRuleException("Não é possível alterar um convite que não está pendente");
        }

        userInvite.setStatus(StatusInviteRequest.CANCELLED);
        userInviteRepository.save(userInvite);
    }

    @Transactional
    public UserInvite create(UserInviteRequestDTO dto, User loggedUser){
        String email = EmailUtils.normalize(dto.email());

        if(userRepository.existsByEmailIgnoreCase(email)){
            throw new BusinessRuleException("Não é possível enviar convite: já existe um usuário com o e-mail " + email);
        }

        // Um convite novo substitui os pendentes para o mesmo e-mail.
        userInviteRepository.findByEmailIgnoreCase(email).stream()
                .filter(invite -> invite.getStatus() == StatusInviteRequest.PENDING)
                .forEach(invite -> invite.setStatus(StatusInviteRequest.CANCELLED));

        UserInvite userInvite = new UserInvite();
        userInvite.setStatus(StatusInviteRequest.PENDING);
        userInvite.setEmail(email);
        userInvite.setRole(dto.role());
        userInvite.setInvitedBy(loggedUser);
        userInvite.setToken(UUID.randomUUID().toString());
        userInvite.setExpiresAt(LocalDateTime.now().plusDays(VALIDITY_DAYS));

        return userInviteRepository.save(userInvite);
    }
}
