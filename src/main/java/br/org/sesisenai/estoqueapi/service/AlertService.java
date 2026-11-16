package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.entity.Alert;
import br.org.sesisenai.estoqueapi.entity.Notification;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.repository.AlertRepository;
import br.org.sesisenai.estoqueapi.repository.NotificationRepository;
import br.org.sesisenai.estoqueapi.repository.UserRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AlertService {

    private final AlertRepository alertRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public AlertService(
        AlertRepository alertRepository,
        NotificationRepository notificationRepository,
        UserRepository userRepository
    ) {
        this.alertRepository = alertRepository;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional 
    public void processStockLevel(Product product) {
        // 1. Aborta se não há controle de estoque mínimo configurado para este produto
        // Sem controle de estoque mínimo
        if (product.getMinStockLevel() == null || product.getMinStockLevel().compareTo(BigDecimal.ZERO) == 0) {
            alertRepository.findByProductIdAndResolvedAtNull(product.getId())
                .ifPresent(alert -> alert.setResolvedAt(LocalDateTime.now()));


            return;
        }

        // Verifica a saúde do estoque: atual <= mínimo?
        boolean isStockLow = product.getCurrentQuantity().compareTo(product.getMinStockLevel()) <= 0;

        if (isStockLow) {
            // ==========================================
            // CENÁRIO 1: ESTOQUE BAIXO (Criar Alerta)
            // ==========================================

            // Se já existe um alerta ativo, aborta para não duplicar
            if (alertRepository.existsByProductIdAndResolvedAtNull(product.getId())) {
                return;
            }

            Alert newAlert = new Alert();
            newAlert.setProduct(product);
            newAlert.setMinStockLevelAtTrigger(product.getMinStockLevel());
            newAlert.setQuantityAtTrigger(product.getCurrentQuantity());
            newAlert.setResolvedAt(null);
            newAlert.setTriggeredAt(LocalDateTime.now());

            Alert savedAlert = alertRepository.save(newAlert);

            createNotification(savedAlert);

        } else {
            // ==========================================
            // CENÁRIO 2: ESTOQUE SAUDÁVEL (Resolver Alerta)
            // ==========================================

            // Busca se há um alerta que ficou aberto no passado
            Optional<Alert> openAlert = alertRepository.findByProductIdAndResolvedAtNull(product.getId());

            // Se encontrou, muda o status para resolvido
            openAlert.ifPresent(alert -> {
                alert.setResolvedAt(LocalDateTime.now());

                alertRepository.save(alert);
            });
        }
    }

    @Transactional(readOnly = true)
    public List<Alert> findAll() {
        return alertRepository.findAllByOrderByTriggeredAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Alert> findActiveAlerts(){
        return alertRepository.findByResolvedAtIsNull();
    }

    @Transactional(readOnly = true)
    public long countActiveAlerts() {
        return alertRepository.countByResolvedAtNull();
    }


    private void createNotification(Alert newAlert){
        List<Notification> notifications = userRepository
            .findByRoleIn(List.of(RoleUser.ADMIN, RoleUser.MANAGER))
            .stream()
            .map(user -> {
                Notification n = new Notification();
                n.setAlert(newAlert);
                n.setUser(user);
                n.setRead(false);
                return n;
            }).toList();

        notificationRepository.saveAll(notifications);
    }

}
