package com.payment.services;

import com.payment.config.AmqpConfig;
import com.payment.domain.transaction.Transaction;
import com.payment.domain.user.User;
import com.payment.dtos.TransactionsDTO;
import com.payment.integration.rabbit.PagamentoConfirmadoEvent;
import com.payment.integration.rabbit.PagamentoPendenteEvent;
import com.payment.repositories.ITransactionRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@Slf4j
public class TransactionService {

    @Autowired
    private UserService service;

    @Autowired
    private ITransactionRepo repo;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    public void publishPagamentoConfirmadoEvent(Transaction transaction) {

        PagamentoConfirmadoEvent pagamentoConfirmadoEvent = new PagamentoConfirmadoEvent(
                transaction.getId(),
                transaction.getReceiver().getEmail(),
                "Pagamento confirmado",
                LocalDateTime.now());

        rabbitTemplate.convertAndSend(AmqpConfig.PAGAMENTO_EXCHANGE,
                AmqpConfig.PAGAMENTO_CONFIRMADO_TRANSACTION,
                pagamentoConfirmadoEvent);

    }

    @Transactional
    public Transaction createTransaction(TransactionsDTO transactionDTO) throws IllegalArgumentException, Exception {
        log.info("Processando pagamento: " + transactionDTO);
        User sender = this.service.findUserById(transactionDTO.senderId());
        User receiver = this.service.findUserById(transactionDTO.receiverId());

        service.validateTransaction(sender, transactionDTO.value());

        boolean isAuthorized = false;

        try {
            isAuthorized = this.authorizeTransaction(sender, transactionDTO.value());
        } catch (Exception e) {

            PagamentoPendenteEvent event = new PagamentoPendenteEvent(
                    transactionDTO.senderId(),
                    transactionDTO.receiverId(),
                    transactionDTO.value(),
                    LocalDateTime.now()
            );

            rabbitTemplate.convertAndSend(
                    AmqpConfig.PAGAMENTO_EXCHANGE,
                    AmqpConfig.TRANSACTION_AUTORIZATION,
                    event
            );

            log.error("Serviço autorizador indisponível! Enviado para Fila Pendente");
            throw new IllegalArgumentException("Serviço autorizador indisponível! Enviado para Fila Pendente");
        }


        if (!isAuthorized) {
            throw new Exception("Transação não autorizada!");
        }

        Transaction transaction = new Transaction();
        transaction.setAmount(transactionDTO.value());
        transaction.setSender(sender);
        transaction.setReceiver(receiver);
        transaction.setTimestamp(LocalDateTime.now());

        sender.setBalance(sender.getBalance().subtract(transactionDTO.value()));
        receiver.setBalance(receiver.getBalance().add(transactionDTO.value()));

        this.repo.save(transaction);
        this.service.saveUser(sender);
        this.service.saveUser(receiver);

        this.publishPagamentoConfirmadoEvent(transaction);
        return transaction;
    }

    public boolean authorizeTransaction(User sender, BigDecimal value) {

        ResponseEntity<Map> authorizationResponse =
                restTemplate.getForEntity("https://util.devi.tools/api/v2/authorize",
//                restTemplate.getForEntity("https://util.devi.tools/api/v2",
                        Map.class);

        if (authorizationResponse.getStatusCode() == HttpStatus.OK && authorizationResponse.getBody() != null) {

            Map body = authorizationResponse.getBody();
            Map data = (Map) body.get("data");

            if (data != null && Boolean.TRUE.equals(data.get("authorization"))) {
                return true;
            }
        }

        return false;
    }
}
