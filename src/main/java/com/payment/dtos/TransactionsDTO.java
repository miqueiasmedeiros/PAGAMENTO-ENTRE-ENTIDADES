package com.payment.dtos;

import java.math.BigDecimal;

public record TransactionsDTO(BigDecimal value, Long senderId, Long receiverId) {

}
