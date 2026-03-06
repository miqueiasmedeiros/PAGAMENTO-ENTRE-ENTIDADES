package com.payment.integration.rabbit;


import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PagamentoPendenteEvent(
        Long senderId,
        Long receiverId,
        BigDecimal value,
        LocalDateTime createdAt
) {
}
