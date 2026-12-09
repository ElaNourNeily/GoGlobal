package tn.esprit.skillforge.catalogue.messaging;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;
import tn.esprit.skillforge.catalogue.service.OutboxService;

/**
 * Expose le retard d'envoi des événements dans /actuator/health. Reste UP : un broker arrêté dégrade la diffusion
 * des événements mais pas le service rendu par le catalogue (il ne doit pas passer DOWN dans Eureka).
 */
@Component("outbox")
public class OutboxHealthIndicator implements HealthIndicator {

    private final OutboxService outbox;

    public OutboxHealthIndicator(OutboxService outbox) {
        this.outbox = outbox;
    }

    @Override
    public Health health() {
        long pending = outbox.nombreEnAttente();
        return Health.up().withDetail("evenementsEnAttente", pending).build();
    }
}
