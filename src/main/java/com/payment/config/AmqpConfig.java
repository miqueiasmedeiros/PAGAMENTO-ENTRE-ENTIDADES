package com.payment.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AmqpConfig {

    public static final String PAGAMENTO_EXCHANGE = "pagamentos";
    public static final String PAGAMENTO_CONFIRMADO_TRANSACTION = "pagamento.confirmado.transaction";
    public static final String PAGAMENTO_NOTIFICACAO = "pagamento.notificacao";
    public static final String PAGAMENTO_CONFIRMADO_NOTIFICACAO_RETRY = "pagamento.confirmado.notificacao.retry";
    public static final String TRANSACTION_AUTORIZATION = "gateway.transaction.autorization";

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public TopicExchange pagamentosExchange() {
        return new TopicExchange(PAGAMENTO_EXCHANGE);
    }

    @Bean
    public Queue pagamentoConfirmadoQueue() {
        return new Queue(PAGAMENTO_CONFIRMADO_TRANSACTION, true);
    }

    @Bean
    public Queue pagamentoConfirmadoNotificacaoQueue() {
        return new Queue(PAGAMENTO_NOTIFICACAO, true);
    }

    @Bean
    public Queue pagamentoConfirmadoNotificacaoRetryQueue() {
        return new Queue(PAGAMENTO_CONFIRMADO_NOTIFICACAO_RETRY, true);
    }
    @Bean
    public Queue pagamentoPendenteAutorizacaoQueue() {
        return new Queue(TRANSACTION_AUTORIZATION, true);
    }

    @Bean
    public Binding bindingPagamentoPendenteAutorizacao(
            Queue pagamentoPendenteAutorizacaoQueue,
            TopicExchange pagamentosExchange) {

        return BindingBuilder
                .bind(pagamentoPendenteAutorizacaoQueue)
                .to(pagamentosExchange)
                .with(TRANSACTION_AUTORIZATION);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);

        template.setMessageConverter(messageConverter());
        return template;
    }

    @Bean
    public Binding bindingPagamentoConfirmado(
            Queue pagamentoConfirmadoQueue,
            TopicExchange pagamentosExchange) {

        return BindingBuilder
                .bind(pagamentoConfirmadoQueue)
                .to(pagamentosExchange)
                .with(PAGAMENTO_CONFIRMADO_TRANSACTION);
    }

    @Bean
    public Binding bindingPagamentoConfirmadoNotificacao(
            Queue pagamentoConfirmadoNotificacaoQueue,
            TopicExchange pagamentosExchange) {

        return BindingBuilder
                .bind(pagamentoConfirmadoNotificacaoQueue)
                .to(pagamentosExchange)
                .with(PAGAMENTO_NOTIFICACAO);
    }
    @Bean
    public Binding bindingPagamentoConfirmadoNotificacaoRetry(
            Queue pagamentoConfirmadoNotificacaoRetryQueue,
            TopicExchange pagamentosExchange) {

        return BindingBuilder
                .bind(pagamentoConfirmadoNotificacaoRetryQueue)
                .to(pagamentosExchange)
                .with(PAGAMENTO_CONFIRMADO_NOTIFICACAO_RETRY);
    }

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        admin.setAutoStartup(true);
        return admin;
    }

}
