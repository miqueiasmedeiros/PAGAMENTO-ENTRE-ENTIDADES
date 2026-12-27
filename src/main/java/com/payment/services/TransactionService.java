package com.payment.services;

import com.payment.config.AmqpConfig;
import com.payment.domain.transaction.Transaction;
import com.payment.domain.user.User;
import com.payment.dtos.TransactionsDTO;
import com.payment.infra.BusinessException;
import com.payment.integration.rabbit.PagamentoConfirmadoEvent;
import com.payment.integration.rabbit.PagamentoPendenteEvent;
import com.payment.repositories.ITransactionRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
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

    @Value("${external.authorizer.url}")
    private String authorizeUrl;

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

    @Transactional(rollbackFor = Exception.class)
    public Transaction createTransaction(TransactionsDTO dto)  {
        log.info("Processando pagamento: {}", dto);

        if (dto.payer() == null || dto.payee() == null){
            throw new BusinessException("payer e payee são obrigatórios!", HttpStatus.BAD_REQUEST);
        }
        if(dto.value() == null || dto.value().compareTo(BigDecimal.ZERO) <= 0){
            throw new BusinessException("O valor deve ser maior que zero!", HttpStatus.BAD_REQUEST);
        }
        if (dto.payer().equals(dto.payee())){
            throw new BusinessException("Pagador e recebedor não podem ser iguais!", HttpStatus.BAD_REQUEST);
        }
        User sender = this.service.findUserByIdForUpdate(dto.payer());
        User receiver = this.service.findUserByIdForUpdate(dto.payee());

        service.validateTransaction(sender, dto.value());

        boolean isAuthorized;

        try {
            isAuthorized = this.authorizeTransaction();
        } catch (RestClientException e) {

            PagamentoPendenteEvent event = new PagamentoPendenteEvent(
                    dto.payer(),
                    dto.payee(),
                    dto.value(),
                    LocalDateTime.now()
            );

            rabbitTemplate.convertAndSend(
                    AmqpConfig.PAGAMENTO_EXCHANGE,
                    AmqpConfig.TRANSACTION_AUTORIZATION,
                    event
            );

            log.error("Serviço autorizador indisponível! Enviado para Fila Pendente");
            throw new BusinessException("Serviço autorizador indisponível! Enviado para Fila Pendente", HttpStatus.ACCEPTED);
        }

        if (!isAuthorized) {
            throw new BusinessException("Transação não autorizada!", HttpStatus.FORBIDDEN);
        }

        Transaction transaction = new Transaction();
        transaction.setAmount(dto.value());
        transaction.setSender(sender);
        transaction.setReceiver(receiver);
        transaction.setTimestamp(LocalDateTime.now());

        sender.setBalance(sender.getBalance().subtract(dto.value()));
        receiver.setBalance(receiver.getBalance().add(dto.value()));

        this.repo.save(transaction);
        this.service.saveUser(sender);
        this.service.saveUser(receiver);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                publishPagamentoConfirmadoEvent(transaction);
            }
        });
        return transaction;
    }

    public boolean authorizeTransaction() {
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(authorizeUrl, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map data = (Map) response.getBody().get("data");
                return data != null && Boolean.TRUE.equals(data.get("authorization"));
            }
            return false;
        } catch (HttpClientErrorException e) {
            // 403 do mock = negado
            return false;
        }
    }
}
