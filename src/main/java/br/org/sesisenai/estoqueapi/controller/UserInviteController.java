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
@PreAuthorize("hasRole('ADMIN')")
@Tag(name="Invite", description="Gerenciamento dos convites.")
public class UserInviteController {
    private final UserInviteService userInviteService;
    private final String frontendUrl;

    public UserInviteController(
            UserInviteService userInviteService,
            @Value("${app.frontend.url}") String frontendUrl
    ) {
        this.userInviteService = userInviteService;
        this.frontendUrl = frontendUrl;
    }

    @GetMapping
    public ResponseEntity<List<UserInviteResponseDTO>> findAll(){
        List<UserInviteResponseDTO> list = userInviteService.findAll().stream()
                .map(UserInviteResponseDTO::from)
                .toList();

        return ResponseEntity.ok(list);
    }

    @PostMapping
    public ResponseEntity<CreateInviteResponseDTO> createInvite(
            @Valid @RequestBody UserInviteRequestDTO dto,
            @AuthenticationPrincipal User loggedUser
    ){
        UserInvite createdInvite = userInviteService.create(dto, loggedUser);
        String inviteLink = frontendUrl + "/aceitar-convite?token=" + createdInvite.getToken();

        return ResponseEntity.status(HttpStatus.CREATED).body(CreateInviteResponseDTO.from(createdInvite, inviteLink));
    }

    @PatchMapping("/{id}/revoke")
    public ResponseEntity<Void> revokeInvite(@PathVariable Long id){
        userInviteService.revoke(id);

        return ResponseEntity.noContent().build();
    }
}
