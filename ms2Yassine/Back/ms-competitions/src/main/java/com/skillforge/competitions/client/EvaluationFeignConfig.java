package com.skillforge.competitions.client;

import feign.Retryer;
import org.springframework.context.annotation.Bean;

public class EvaluationFeignConfig {

    @Bean
    public Retryer retryer() {

        return new Retryer.Default(
                100,
                1000,
                3
        );
    }
}