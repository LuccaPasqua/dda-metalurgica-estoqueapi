package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.entity.Alert;
import br.org.sesisenai.estoqueapi.entity.Notification;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.repository.AlertRepository;
import br.org.sesisenai.estoqueapi.repository.NotificationRepository;
import br.org.sesisenai.estoqueapi.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock private AlertRepository alertRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;

    @Captor private ArgumentCaptor<Alert> alertCaptor;
    @Captor private ArgumentCaptor<Iterable<Notification>> notificationsCaptor;

    @InjectMocks private AlertService alertService;

    @Test
    void saldoNoMinimoCriaAlertaENotificaGestoresAtivos() {
        Product product = product("10", "10");
        User manager = new User();
        manager.setId(2L);

        when(alertRepository.existsByProductIdAndResolvedAtNull(1L)).thenReturn(false);
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findByRoleInAndDeactivatedAtIsNull(anyList())).thenReturn(List.of(manager));

        alertService.processStockLevel(product);

        verify(alertRepository).save(alertCaptor.capture());
        assertThat(alertCaptor.getValue().getQuantityAtTrigger()).isEqualByComparingTo("10");
        assertThat(alertCaptor.getValue().getMinStockLevelAtTrigger()).isEqualByComparingTo("10");
        assertThat(alertCaptor.getValue().getResolvedAt()).isNull();

        verify(notificationRepository).saveAll(notificationsCaptor.capture());
        assertThat(notificationsCaptor.getValue()).hasSize(1);
    }

    @Test
    void naoDuplicaAlertaQueJaEstaAtivo() {
        when(alertRepository.existsByProductIdAndResolvedAtNull(1L)).thenReturn(true);

        alertService.processStockLevel(product("3", "10"));

        verify(alertRepository, never()).save(any());
        verifyNoInteractions(notificationRepository);
    }

    @Test
    void resolveAlertaQuandoSaldoVoltaAcimaDoMinimo() {
        Alert openAlert = new Alert();
        when(alertRepository.findByProductIdAndResolvedAtNull(1L)).thenReturn(Optional.of(openAlert));

        alertService.processStockLevel(product("30", "10"));

        assertThat(openAlert.getResolvedAt()).isNotNull();
        verify(alertRepository).save(openAlert);
    }

    @Test
    void produtoSemMinimoNaoGeraAlertaEEncerraOQueEstavaAberto() {
        Alert openAlert = new Alert();
        when(alertRepository.findByProductIdAndResolvedAtNull(1L)).thenReturn(Optional.of(openAlert));

        alertService.processStockLevel(product("0", "0"));

        assertThat(openAlert.getResolvedAt()).isNotNull();
        verify(alertRepository, never()).existsByProductIdAndResolvedAtNull(any());
        verifyNoInteractions(notificationRepository);
    }

    private static Product product(String quantity, String minimum) {
        Product product = new Product();
        product.setId(1L);
        product.setCurrentQuantity(new BigDecimal(quantity));
        product.setMinStockLevel(new BigDecimal(minimum));
        return product;
    }
}
