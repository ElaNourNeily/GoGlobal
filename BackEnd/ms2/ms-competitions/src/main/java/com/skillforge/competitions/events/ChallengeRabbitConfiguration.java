package com.skillforge.competitions.events;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "skillforge.challenge.events-enabled", havingValue = "true")
class ChallengeRabbitConfiguration {
    @Bean
    TopicExchange challengeEventsExchange(@Value("${skillforge.challenge.exchange:skillforge.events}") String name) {
        return new TopicExchange(name);
    }
}
