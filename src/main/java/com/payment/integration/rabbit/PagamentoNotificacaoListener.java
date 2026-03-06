package com.payment.integration.rabbit;

import com.payment.config.AmqpConfig;
import com.payment.services.NotificationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PagamentoNotificacaoListener {
    private final NotificationService notificationService;

    public PagamentoNotificacaoListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = AmqpConfig.PAGAMENTO_NOTIFICACAO)
    public void handleNotificacao(PagamentoNotificacaoEvent event) {

        try {

            notificationService.sendNotification(
                    event.email(),
                    event.message()
            );

        } catch (Exception e) {

            throw new RuntimeException("Erro ao enviar notificação");

        }
    }

}
