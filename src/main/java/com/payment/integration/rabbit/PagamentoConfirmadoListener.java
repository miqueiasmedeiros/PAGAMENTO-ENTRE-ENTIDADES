package com.payment.integration.rabbit;

import com.payment.config.AmqpConfig;
import com.payment.domain.transaction.Transaction;
import com.payment.repositories.ITransactionRepo;
import com.payment.services.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PagamentoConfirmadoListener {

    private final RabbitTemplate rabbitTemplate;

    public PagamentoConfirmadoListener(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = AmqpConfig.PAGAMENTO_CONFIRMADO_TRANSACTION)
    public void handlePagamentoConfirmado(PagamentoConfirmadoEvent event){

        PagamentoNotificacaoEvent pagamentoNotificacaoEvent = new PagamentoNotificacaoEvent(event.transactionId(), event.email(), event.message(), event.timestamp());
       log.info("Pagamento confirmado: " + event);

        rabbitTemplate.convertAndSend(
                AmqpConfig.PAGAMENTO_EXCHANGE,
                AmqpConfig.PAGAMENTO_NOTIFICACAO,
                pagamentoNotificacaoEvent
        );
    }
}
