package com.skillforge.competitions.config;

import org.springframework.amqp.core.FanoutExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE =
            "skillforge.challenge.completed";

    @Bean
    public FanoutExchange challengeExchange() {

        return new FanoutExchange(
                EXCHANGE,
                true,
                false
        );
    }
}