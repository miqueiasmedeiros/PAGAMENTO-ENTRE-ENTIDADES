package com.payment.services;

import com.payment.domain.user.User;
import com.payment.domain.user.UserType;
import com.payment.infra.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertThrows;

class UserServiceTest {

    private final UserService service = new UserService();

    @Test
    void merchantCannotSend() {
        User merchant = new User();
        merchant.setUserType(UserType.MERCHANT);
        merchant.setBalance(BigDecimal.TEN);
        assertThrows(BusinessException.class,
                () -> service.validateTransaction(merchant, BigDecimal.ONE));
    }

    @Test
    void insufficientBalance() {
        User common = new User();
        common.setUserType(UserType.COMMON);
        common.setBalance(BigDecimal.ONE);
        assertThrows(BusinessException.class,
                () -> service.validateTransaction(common, BigDecimal.TEN));
    }
}