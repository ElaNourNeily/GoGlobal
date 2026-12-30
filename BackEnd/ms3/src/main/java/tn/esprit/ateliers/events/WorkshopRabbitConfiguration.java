package tn.esprit.ateliers.events;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "skillforge.workshop.events-enabled", havingValue = "true")
class WorkshopRabbitConfiguration {
    @Bean
    TopicExchange workshopEventsExchange(@Value("${skillforge.workshop.exchange:skillforge.events}") String name) {
        return new TopicExchange(name);
    }
}
