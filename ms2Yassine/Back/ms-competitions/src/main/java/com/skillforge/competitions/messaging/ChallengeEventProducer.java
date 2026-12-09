package com.skillforge.competitions.messaging;

import com.skillforge.competitions.config.RabbitMQConfig;
import com.skillforge.competitions.dto.ChallengeCompletedEvent;

import jakarta.annotation.PostConstruct;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessageDeliveryMode;

import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.stereotype.Component;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class ChallengeEventProducer {

    private final RabbitTemplate rabbitTemplate;

    private final ObjectMapper objectMapper;

    @PostConstruct
    public void configureCallbacks() {

        rabbitTemplate.setConfirmCallback(
                (correlation, ack, cause) -> {

                    if (ack) {

                        log.info(
                                "Message accepte par RabbitMQ : {}",
                                correlation
                        );

                    } else {

                        log.error(
                                "Message refuse : {}",
                                cause
                        );
                    }
                }
        );

        rabbitTemplate.setReturnsCallback(returned -> {

            log.error(
                    "Message non route : {}",
                    returned.getMessage()
                            .getMessageProperties()
                            .getMessageId()
            );
        });
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void envoyerEvenement(
            ChallengeCompletedEvent event) {

        try {

            MessageProperties properties =
                    new MessageProperties();

            properties.setContentType(
                    "application/json"
            );

            properties.setContentEncoding("UTF-8");

            properties.setMessageId(event.eventId());

            properties.setType(event.eventType());

            properties.setDeliveryMode(
                    MessageDeliveryMode.PERSISTENT
            );

            Message message = new Message(

                    objectMapper.writeValueAsBytes(event),

                    properties
            );

            rabbitTemplate.send(

                    RabbitMQConfig.EXCHANGE,

                    "",

                    message,

                    new CorrelationData(event.eventId())
            );

            log.info(
                    "Evenement soumis a RabbitMQ : {}",
                    event.eventId()
            );

        } catch (RuntimeException ex) {

            log.error(
                    "Echec publication evenement {}",
                    event.eventId(),
                    ex
            );
        }
    }
}