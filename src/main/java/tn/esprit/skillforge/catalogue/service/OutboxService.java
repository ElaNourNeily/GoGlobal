package tn.esprit.skillforge.catalogue.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.skillforge.catalogue.domain.OutboxEvent;
import tn.esprit.skillforge.catalogue.messaging.FormationPublishedEvent;
import tn.esprit.skillforge.catalogue.repository.OutboxEventRepository;

import java.util.List;
import java.util.UUID;

/**
 * Écriture et lecture de la boîte d'envoi (outbox). {@link #enregistrer} participe à la transaction métier en cours :
 * l'événement n'existe que si la publication est réellement validée en base.
 */
@Service
@Transactional
public class OutboxService {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public OutboxEvent enregistrer(FormationPublishedEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            return repository.save(new OutboxEvent(event.eventId(), event.formationId(), event.eventType(),
                    FormationPublishedEvent.ROUTING_KEY, payload));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation de l'événement impossible", e);
        }
    }

    @Transactional(readOnly = true)
    public List<OutboxEvent> enAttente(int max) {
        return repository.findByPublishedAtIsNullOrderByCreatedAtAsc(PageRequest.of(0, max));
    }

    @Transactional(readOnly = true)
    public long nombreEnAttente() {
        return repository.countByPublishedAtIsNull();
    }

    public void marquerPublie(UUID id) {
        repository.findById(id).ifPresent(OutboxEvent::marquerPublie);
    }

    public void marquerEchec(UUID id, String erreur) {
        repository.findById(id).ifPresent(e -> e.marquerEchec(erreur));
    }
}
