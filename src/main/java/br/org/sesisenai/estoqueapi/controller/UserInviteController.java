package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.CreateInviteResponseDTO;
import br.org.sesisenai.estoqueapi.dto.UserInviteRequestDTO;
import br.org.sesisenai.estoqueapi.dto.UserInviteResponseDTO;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.entity.UserInvite;
import br.org.sesisenai.estoqueapi.service.UserInviteService;
import br.org.sesisenai.estoqueapi.util.ResourceLocation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/invites")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Convites", description = "Convites de novos usuários (somente ADMIN).")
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
    @Operation(summary = "Lista os convites (mais recentes primeiro)")
    @ApiResponse(responseCode = "200", description = "Lista de convites.")
    public ResponseEntity<List<UserInviteResponseDTO>> findAll(){
        List<UserInviteResponseDTO> list = userInviteService.findAll().stream()
                .map(UserInviteResponseDTO::from)
                .toList();

        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um convite pelo id")
    @ApiResponse(responseCode = "200", description = "Convite encontrado.")
    public ResponseEntity<UserInviteResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(UserInviteResponseDTO.from(userInviteService.findById(id)));
    }

    @PostMapping
    @Operation(summary = "Cria um convite e devolve o link de cadastro para repassar ao usuário")
    @ApiResponse(responseCode = "201", description = "Convite criado; o cabeçalho Location aponta para ele.")
    public ResponseEntity<CreateInviteResponseDTO> createInvite(
            @Valid @RequestBody UserInviteRequestDTO dto,
            @AuthenticationPrincipal User loggedUser
    ){
        UserInvite createdInvite = userInviteService.create(dto, loggedUser);
        String inviteLink = frontendUrl + "/aceitar-convite?token=" + createdInvite.getToken();

        return ResponseEntity.created(ResourceLocation.of(createdInvite.getId()))
                .body(CreateInviteResponseDTO.from(createdInvite, inviteLink));
    }

    @PatchMapping("/{id}/revoke")
    @Operation(summary = "Revoga um convite pendente")
    @ApiResponse(responseCode = "204", description = "Convite revogado.")
    public ResponseEntity<Void> revokeInvite(@PathVariable Long id){
        userInviteService.revoke(id);

        return ResponseEntity.noContent().build();
    }
}
