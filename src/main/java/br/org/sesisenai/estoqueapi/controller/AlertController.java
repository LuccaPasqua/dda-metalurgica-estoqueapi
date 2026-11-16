package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.AlertResponseDTO;
import br.org.sesisenai.estoqueapi.entity.Alert;
import br.org.sesisenai.estoqueapi.service.AlertService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@Tag(name="Alert", description="Gerenciamento dos alertas.")
public class AlertController {
    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public ResponseEntity<List<AlertResponseDTO>> findALl(){
        List<AlertResponseDTO> list = alertService.findAll()
                .stream()
                .map(this::toResponseDTO)
                .toList();

        return ResponseEntity.ok(list);
    }

    @GetMapping("/active")
    public ResponseEntity<List<AlertResponseDTO>> findActiveAlerts() {
        List <AlertResponseDTO> list = alertService.findActiveAlerts()
                .stream()
                .map(this::toResponseDTO)
                .toList();

        return ResponseEntity.ok(list);
    }


    @GetMapping("/count-active")
    public ResponseEntity<Long> countActive(){
        return ResponseEntity.ok(alertService.countActiveAlerts());
    }


    private AlertResponseDTO toResponseDTO(Alert alert){
        return new AlertResponseDTO(
                alert.getId(),
                alert.getProduct().getId(),
                alert.getProduct().getName(),
                alert.getMinStockLevelAtTrigger(),
                alert.getQuantityAtTrigger(),
                alert.getResolvedAt(),
                alert.getTriggeredAt()
        );
    }
}
