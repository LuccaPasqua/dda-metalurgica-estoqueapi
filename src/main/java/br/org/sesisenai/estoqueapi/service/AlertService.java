package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.entity.Alert;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.repository.AlertRepository;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AlertService {

    private final ProductRepository productRepository;
    private final AlertRepository alertRepository;

    public AlertService(ProductRepository productRepository, AlertRepository alertRepository) {
        this.productRepository = productRepository;
        this.alertRepository = alertRepository;
    }

    public void processStockLevel(Product product) {
        // 1. Aborta se não há controle de estoque mínimo configurado para este produto
        if (product.getMinStockLevel() == null || product.getMinStockLevel().compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        // Verifica a saúde do estoque: atual <= mínimo?
        boolean isStockLow = product.getCurrentQuantity().compareTo(product.getMinStockLevel()) <= 0;

        if (isStockLow) {
            // ==========================================
            // CENÁRIO 1: ESTOQUE BAIXO (Criar Alerta)
            // ==========================================

            // Se já existe um alerta ativo, aborta para não duplicar
            if (alertRepository.existsByProductIdAndResolvedFalse(product.getId())) {
                return;
            }

            Alert newAlert = new Alert();
            newAlert.setProduct(product);
            newAlert.setMinStockLevelAtTrigger(product.getMinStockLevel());
            newAlert.setQuantityAtTrigger(product.getCurrentQuantity());
            newAlert.setResolved(false);
            newAlert.setTriggeredAt(LocalDateTime.now());

            alertRepository.save(newAlert);

        } else {
            // ==========================================
            // CENÁRIO 2: ESTOQUE SAUDÁVEL (Resolver Alerta)
            // ==========================================

            // Busca se há um alerta que ficou aberto no passado
            Optional<Alert> openAlert = alertRepository.findByProductIdAndResolvedFalse(product.getId());

            // Se encontrou, muda o status para resolvido
            openAlert.ifPresent(alert -> {
                alert.setResolved(true);

                // Dica: Se você adicionar um campo 'resolvedAt' na sua entidade Alert,
                // você pode registrar a data exata da normalização do estoque aqui:
                // alert.setResolvedAt(LocalDateTime.now());

                alertRepository.save(alert);
            });
        }
    }

    @Transactional()
    public List<Alert> findAll() {
        return alertRepository.findAllByOrderByTriggeredAtDesc();
    }

    @Transactional()
    public List<Alert> findActiveAlerts(){
        return alertRepository.findByResolved(false);
    }

    @Transactional()
    public long countActiveAlerts() {
        return alertRepository.countByResolvedFalse();
    }


}
