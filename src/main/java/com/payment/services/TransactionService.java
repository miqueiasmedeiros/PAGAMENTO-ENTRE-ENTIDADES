package com.payment.services;

import com.payment.domain.transaction.Transaction;
import com.payment.domain.user.User;
import com.payment.dtos.TransactionsDTO;
import com.payment.repositories.ITransactionRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class TransactionService {

    @Autowired
    private UserService service;

    @Autowired
    private ITransactionRepo repo;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private NotificationService notificationService;

    public Transaction createTransaction(TransactionsDTO transactionDTO) throws Exception {
            User sender = this.service.findUserById(transactionDTO.senderId());
            User receiver = this.service.findUserById(transactionDTO.receiverId());

            service.validateTransaction(sender, transactionDTO.value());

            boolean isAuthorized = this.authorizeTransaction(sender, transactionDTO.value());
            if (!isAuthorized){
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

            this.notificationService.sendNotification(sender, "Transação realizada com sucesso!");
            this.notificationService.sendNotification(receiver, "Transação recebida com sucesso!");


            return transaction;
    }

    public boolean authorizeTransaction(User sender, BigDecimal value){
      ResponseEntity<Map> authorizationResponse = restTemplate.getForEntity("https://util.devi.tools/api/v2/authorize", Map.class);
        if (authorizationResponse.getStatusCode() == HttpStatus.OK && authorizationResponse.getBody() != null){

            Map body = authorizationResponse.getBody();
            Map data = (Map) body.get("data");

            if (data != null && Boolean.TRUE.equals(data.get("authorization"))){
                return true;

            }
        }
        return false;
    }
}
