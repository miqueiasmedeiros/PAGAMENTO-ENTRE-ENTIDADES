package com.payment.services;

import com.payment.domain.user.User;
import com.payment.domain.user.UserType;
import com.payment.dtos.UserDTO;
import com.payment.infra.BusinessException;
import com.payment.repositories.IUserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.expression.ExpressionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.List;

@Service
public class UserService {

    @Autowired
    private IUserRepo repo;

    @Autowired
    private PasswordEncoder passwordEncoder;


    public void validateTransaction(User sender, BigDecimal amount) throws BusinessException {
        if (sender.getUserType() == UserType.MERCHANT){
            throw new BusinessException("Logista não pode realizar transferências!", HttpStatus.FORBIDDEN);
        }
        if (sender.getBalance().compareTo(amount) < 0){
            throw new BusinessException("Saldo insuficiente!", HttpStatus.UNPROCESSABLE_ENTITY);
        }
    }

    public User findUserById(Long id){
        return this.repo.findById(id).orElseThrow(()-> new BusinessException("Usuário não encontrado", HttpStatus.NOT_FOUND));
    }

    public User findUserByIdForUpdate(Long id){
        return this.repo.findByIdForUpdate(id).orElseThrow(()-> new BusinessException("Usuário não encontrado", HttpStatus.NOT_FOUND));
    }

    public User createUser(UserDTO data){
            User newUser = new User(data);

            newUser.setPassword(passwordEncoder.encode(data.password()));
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
