package com.skillforge.evaluations.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ pour MS4-Évaluations.
 * MS4 est UNIQUEMENT PRODUCTEUR (publie AssessmentValidated).
 * 
 * DISABLED BY DEFAULT - To enable:
 * 1. Uncomment spring-boot-starter-amqp in pom.xml
 * 2. Uncomment RabbitMQ properties in application.properties
 * 3. Start RabbitMQ server
 * 
 * Architecture événementielle :
 * - Exchange : skillforge.events (TopicExchange durable, partagé par tous les MS)
 * - Routing key : assessment.validated
 * - Consommateurs : MS5-Certifications, MS6-Notifications
 */
@Configuration
@ConditionalOnProperty(name = "spring.rabbitmq.host")
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "skillforge.events";
    public static final String ROUTING_KEY_ASSESSMENT_VALIDATED = "assessment.validated";
    
    // Queue de démonstration (optionnelle, pour tester localement)
    public static final String DEMO_QUEUE_NAME = "ms4.assessment.validated.demo";

    /**
     * Exchange principal de SkillForge (Topic Exchange).
     * Durable = persiste même si RabbitMQ redémarre.
     */
    @Bean
    public TopicExchange skillforgeExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    /**
     * Convertisseur JSON pour sérialiser les événements.
     * Utilise Jackson au lieu de la sérialisation Java native.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * Template RabbitMQ configuré avec le convertisseur JSON.
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }

    /**
     * Queue de démonstration pour tester localement (activée via property).
     * Permet de vérifier que les événements sont bien publiés SANS avoir MS5/MS6 démarrés.
     * Production : cette queue ne doit PAS être créée (MS5/MS6 créent leurs propres queues).
     */
    @Bean
    @ConditionalOnProperty(name = "skillforge.demo-consumer", havingValue = "true")
    public Queue demoQueue() {
        return new Queue(DEMO_QUEUE_NAME, true, false, false);
    }

    /**
     * Binding de la queue demo vers l'exchange (uniquement si demo activée).
     */
    @Bean
    @ConditionalOnProperty(name = "skillforge.demo-consumer", havingValue = "true")
    public Binding demoBinding(Queue demoQueue, TopicExchange skillforgeExchange) {
        return BindingBuilder.bind(demoQueue)
                .to(skillforgeExchange)
                .with(ROUTING_KEY_ASSESSMENT_VALIDATED);
    }
}
