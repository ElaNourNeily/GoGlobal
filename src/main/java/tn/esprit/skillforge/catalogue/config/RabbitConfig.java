package tn.esprit.skillforge.catalogue.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cours RabbitMQ : « le Producer publie toujours vers un Exchange, jamais directement vers une Queue » et « c'est le
 * Consumer qui déclare la queue ». MS1 (producer) ne déclare donc QUE l'exchange topic commun ; MS3 et MS6 déclarent
 * leur propre queue et la lient avec la routing key {@code formation.published}.
 */
@Configuration
public class RabbitConfig {

    @Bean
    TopicExchange skillforgeEventsExchange(@Value("${skillforge.events.exchange:skillforge.events}") String name) {
        return new TopicExchange(name, true, false);
    }
}
