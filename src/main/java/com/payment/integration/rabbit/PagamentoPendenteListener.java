package com.payment.integration.rabbit;

import com.payment.config.AmqpConfig;
import com.payment.domain.transaction.Transaction;
import com.payment.dtos.TransactionsDTO;
import com.payment.services.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor

public class PagamentoPendenteListener {


    private final TransactionService transactionService;


    @RabbitListener(queues = AmqpConfig.TRANSACTION_AUTORIZATION)
    public void processarPagamento(PagamentoPendenteEvent event) {
        log.info("Processando pagamento pendente: " + event);
        try {
            TransactionsDTO transaction = new TransactionsDTO(event.value(), event.senderId(), event.receiverId());

            Thread.sleep(10000);

            transactionService.createTransaction(transaction);
        }catch (Exception e) {

            log.error("Erro ao processar pagamento pendente");
        }




    }
}
