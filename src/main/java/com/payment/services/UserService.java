package com.payment.services;

import com.payment.domain.user.User;
import com.payment.domain.user.UserType;
import com.payment.dtos.UserDTO;
import com.payment.repositories.IUserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.expression.ExpressionException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.List;

@Service
public class UserService {

    @Autowired
    private IUserRepo repo;

    public void validateTransaction(User sender, BigDecimal amount) throws Exception {
        if (sender.getUserType() == UserType.MERCHANT){
            throw new Exception("Usuário do tipo logista não autorizado realizar transação de pagamento.");
        }
        if (sender.getBalance().compareTo(amount) < 0){
            throw new Exception("Saldo insuficiente!");
        }
    }

    public User findUserById(Long id){
        return this.repo.findById(id).orElseThrow(()-> new RuntimeException("Usuário não encontrado"));
    }

    public User createUser(UserDTO data){
            User newUser = new User(data);
            this.saveUser(newUser);
            return newUser;
    }
    public List<User> getAllUsers(){
         return this.repo.findAll();
    }

    public void saveUser(User user){
        this.repo.save(user);
    }
}
