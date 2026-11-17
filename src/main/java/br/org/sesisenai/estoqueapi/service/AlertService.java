package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.entity.Alert;
import br.org.sesisenai.estoqueapi.entity.Notification;
import br.org.sesisenai.estoqueapi.entity.Product;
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

    // Chamado sempre que o saldo ou o mínimo de um produto mudam (movimentação, cadastro e edição).
    @Transactional 
    public void processStockLevel(Product product) {
        // Sem controle de estoque mínimo (mínimo zero): o produto não é monitorado.
        // Se havia um alerta aberto, ele é encerrado. Mesma regra do StockStatus.
        if (product.getMinStockLevel() == null || product.getMinStockLevel().signum() <= 0) {
            alertRepository.findByProductIdAndResolvedAtNull(product.getId())
                .ifPresent(alert -> alert.setResolvedAt(LocalDateTime.now()));
            return;
        }

        BigDecimal currentQuantity = product.getCurrentQuantity() != null ? product.getCurrentQuantity() : BigDecimal.ZERO;

        // Verifica a saúde do estoque: atual <= mínimo?
        boolean isStockLow = currentQuantity.compareTo(product.getMinStockLevel()) <= 0;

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
            newAlert.setQuantityAtTrigger(currentQuantity);
            newAlert.setResolvedAt(null);
            newAlert.setTriggeredAt(LocalDateTime.now());

            Alert savedAlert = alertRepository.save(newAlert);
            createNotification(savedAlert);
        } else {
            // ==========================================
            // CENÁRIO 2: ESTOQUE SAUDÁVEL (Resolver Alerta)
            // ==========================================
            Optional<Alert> openAlert = alertRepository.findByProductIdAndResolvedAtNull(product.getId());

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
        return alertRepository.findByResolvedAtIsNullOrderByTriggeredAtDesc();
    }

    @Transactional(readOnly = true)
    public long countActiveAlerts() {
        return alertRepository.countByResolvedAtNull();
    }

    // Usado ao excluir um produto (só permitido quando ele não tem movimentações nem compras).
    @Transactional
    public void deleteAllForProduct(Long productId) {
        notificationRepository.deleteByAlertProductId(productId);
        alertRepository.deleteByProductId(productId);
    }

    // Avisa gestores e administradores ativos.
    private void createNotification(Alert newAlert){
        List<Notification> notifications = userRepository
            .findByRoleInAndDeactivatedAtIsNull(List.of(RoleUser.ADMIN, RoleUser.MANAGER))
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
