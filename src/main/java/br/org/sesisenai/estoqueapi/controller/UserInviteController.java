package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.CreateInviteResponseDTO;
import br.org.sesisenai.estoqueapi.dto.UserInviteRequestDTO;
import br.org.sesisenai.estoqueapi.dto.UserInviteResponseDTO;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.entity.UserInvite;
import br.org.sesisenai.estoqueapi.service.UserInviteService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/invite")
@Tag(name="Invite", description="Gerenciamento dos convites.")
public class UserInviteController {
    private final UserInviteService userInviteService;
    
    @Value("${app.frontend.url}") 
    private String prefix;

    public UserInviteController(UserInviteService userInviteService) {
        this.userInviteService = userInviteService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserInviteResponseDTO>> findAll(){
        List<UserInviteResponseDTO> list = userInviteService.findAll().stream()
                .map(this::toResponseDTO)
                .toList();

        return ResponseEntity.ok(list);
    }


    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CreateInviteResponseDTO> createInvite(
            @Valid @RequestBody UserInviteRequestDTO dto,
            @AuthenticationPrincipal User loggedUser
    ){
        UserInvite createdInvite = userInviteService.create(dto, loggedUser);

        return ResponseEntity.status(HttpStatus.CREATED).body(toResponseCreateDTO(createdInvite));
    }


    @PatchMapping("/{id}/revoke")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> revokeInvite(@PathVariable Long id){

        userInviteService.revoke(id);

        return ResponseEntity.noContent().build();
    }



    private UserInviteResponseDTO toResponseDTO(UserInvite userInvite) {
        return new UserInviteResponseDTO(
            userInvite.getId(),
            userInvite.getInvitedBy().getId(),
            userInvite.getEmail(),
            userInvite.getRole(),
            userInvite.getStatus(),
            userInvite.getExpiresAt(),
            userInvite.getCreatedAt()
        );
    }


    private CreateInviteResponseDTO toResponseCreateDTO(UserInvite userInvite) {
        

        return new CreateInviteResponseDTO(
                userInvite.getId(),
                userInvite.getInvitedBy().getId(),
                userInvite.getEmail(),
                userInvite.getRole(),
                userInvite.getStatus(),
                userInvite.getExpiresAt(),
                userInvite.getCreatedAt(),
                prefix +"/invites/accept?token="+ userInvite.getToken()
        );
    }
}
