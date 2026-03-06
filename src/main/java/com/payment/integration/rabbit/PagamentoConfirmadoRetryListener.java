package com.payment.integration.rabbit;

import com.payment.config.AmqpConfig;
import com.payment.services.NotificationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PagamentoConfirmadoRetryListener {

    private final NotificationService notificationService;
    public PagamentoConfirmadoRetryListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = AmqpConfig.PAGAMENTO_CONFIRMADO_NOTIFICACAO_RETRY)
    public void handleRetry(PagamentoConfirmadoEvent pagamentoConfirmadoEvent) {
        try {
            notificationService.sendNotification(
                    pagamentoConfirmadoEvent.email(),
                    pagamentoConfirmadoEvent.message()
            );
        }catch (Exception e) {
            System.out.println("Retry falhou novamente");
        }
    }
}
