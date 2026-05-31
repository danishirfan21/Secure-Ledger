package com.danish.secureledger.event;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.messaging.rabbitmq.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitMqConfig {

    public static final String TRANSFER_EXCHANGE = "secureledger.transfer.exchange";
    public static final String TRANSFER_COMPLETED_QUEUE = "secureledger.transfer.completed.queue";
    public static final String TRANSFER_COMPLETED_ROUTING_KEY = "transfer.completed";

    @Bean
    DirectExchange transferExchange() {
        return new DirectExchange(TRANSFER_EXCHANGE, true, false);
    }

    @Bean
    Queue transferCompletedQueue() {
        return new Queue(TRANSFER_COMPLETED_QUEUE, true);
    }

    @Bean
    Binding transferCompletedBinding(Queue transferCompletedQueue, DirectExchange transferExchange) {
        return BindingBuilder.bind(transferCompletedQueue)
                .to(transferExchange)
                .with(TRANSFER_COMPLETED_ROUTING_KEY);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter);
        return rabbitTemplate;
    }

    @Bean
    SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            MessageConverter jsonMessageConverter
    ) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        return factory;
    }
}
