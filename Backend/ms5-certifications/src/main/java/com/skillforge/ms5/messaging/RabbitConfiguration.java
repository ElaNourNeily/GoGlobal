package com.skillforge.ms5.messaging;
import org.springframework.amqp.core.Queue;import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;import org.springframework.beans.factory.annotation.Value;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.context.annotation.*;
@Configuration public class RabbitConfiguration{
 @Bean @ConditionalOnProperty(name="app.messaging.consumer-enabled",havingValue="true") Queue resultsQueue(@Value("${app.messaging.results-queue}")String name){return new Queue(name,true);}
 @Bean Jackson2JsonMessageConverter rabbitJsonConverter(){return new Jackson2JsonMessageConverter();}
}
