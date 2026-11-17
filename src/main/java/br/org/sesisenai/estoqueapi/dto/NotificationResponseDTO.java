package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.Notification;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record NotificationResponseDTO(
    Long id,
    Long alertId,
    Long productId,
    String productCode,
    String productName,
    BigDecimal quantityAtTrigger,
    BigDecimal minStockLevelAtTrigger,
    boolean alertResolved,
    boolean read,
    LocalDateTime sentAt
) {
    public static NotificationResponseDTO from(Notification notification) {
        return new NotificationResponseDTO(
                notification.getId(),
                notification.getAlert().getId(),
                notification.getAlert().getProduct().getId(),
                notification.getAlert().getProduct().getCode(),
                notification.getAlert().getProduct().getName(),
                notification.getAlert().getQuantityAtTrigger(),
                notification.getAlert().getMinStockLevelAtTrigger(),
                notification.getAlert().getResolvedAt() != null,
                notification.getRead(),
                notification.getSentAt()
        );
    }
}
