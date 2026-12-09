package tn.esprit.skillforge.catalogue.messaging;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Événement « FormationPublished » (contrat versionné, consommé par MS3 Ateliers et MS6 Feedbacks).
 * <ul>
 *   <li>exchange : {@code skillforge.events} (topic) ; routing key : {@code formation.published}</li>
 *   <li>{@code eventId} : clé d'idempotence — un consommateur doit ignorer un eventId déjà traité</li>
 *   <li>{@code version} : version de CONTENU publiée ; une republication a une version supérieure</li>
 * </ul>
 */
@Schema(description = "Événement FormationPublished v1")
public record FormationPublishedEvent(
        UUID eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        UUID formationId,
        String titre,
        String categorie,
        String niveau,
        int version,
        int nombreModules,
        List<UUID> prerequisObligatoires) {

    public static final String TYPE = "FormationPublished";
    public static final String ROUTING_KEY = "formation.published";
    public static final int EVENT_VERSION = 1;
}
