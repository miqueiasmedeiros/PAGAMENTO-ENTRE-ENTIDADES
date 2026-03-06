package com.payment.integration.rabbit;

import java.time.LocalDateTime;

public record PagamentoNotificacaoEvent(
        Long transactionId,
        String email,
        String message,
        LocalDateTime timestamp
) {
}
