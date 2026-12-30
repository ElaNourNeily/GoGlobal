package com.skillforge.ms5.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfiguration {
    @Bean
    TopicExchange skillForgeEvents() {
        return new TopicExchange("skillforge.events");
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.consumer-enabled", havingValue = "true")
    Queue resultsQueue(@Value("${app.messaging.results-queue}") String name) {
        return new Queue(name, true);
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.consumer-enabled", havingValue = "true")
    Binding assessmentBinding(@Qualifier("resultsQueue") Queue queue, TopicExchange skillForgeEvents) {
        return BindingBuilder.bind(queue).to(skillForgeEvents).with("assessment.validated");
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.workshop-consumer-enabled", havingValue = "true")
    Queue workshopQueue(@Value("${app.messaging.workshop-queue}") String name) {
        return new Queue(name, true);
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.workshop-consumer-enabled", havingValue = "true")
    Binding workshopBinding(@Qualifier("workshopQueue") Queue queue, TopicExchange skillForgeEvents) {
        return BindingBuilder.bind(queue).to(skillForgeEvents).with("workshop.completed");
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.challenge-consumer-enabled", havingValue = "true")
    Queue challengeQueue(@Value("${app.messaging.challenge-queue}") String name) {
        return new Queue(name, true);
    }

    @Bean
    @ConditionalOnProperty(name = "app.messaging.challenge-consumer-enabled", havingValue = "true")
    Binding challengeBinding(@Qualifier("challengeQueue") Queue queue, TopicExchange skillForgeEvents) {
        return BindingBuilder.bind(queue).to(skillForgeEvents).with("challenge.completed");
    }

    @Bean
    Jackson2JsonMessageConverter rabbitJsonConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
