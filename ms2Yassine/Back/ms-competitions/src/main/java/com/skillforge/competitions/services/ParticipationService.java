package com.skillforge.competitions.services;

import com.skillforge.competitions.dto.Dtos.*;
import com.skillforge.competitions.dto.ChallengeCompletedEvent;

import com.skillforge.competitions.entities.*;
import com.skillforge.competitions.enums.*;

import com.skillforge.competitions.exceptions.BusinessException;

import com.skillforge.competitions.mappers.Ms2Mapper;

import com.skillforge.competitions.repositories.ParticipationRepository;

import com.skillforge.competitions.specifications.RechercheSpecifications;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.math.BigDecimal;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class ParticipationService {

    private final ParticipationRepository repository;

    private final DefiService defiService;

    private final CompetitionService competitionService;

    private final ApplicationEventPublisher eventPublisher;

    // ========================================
    // INSCRIPTION
    // ========================================

    public ParticipationResponse inscrire(
            ParticipationRequest req) {

        Competition c =
                defiService.verrouillerCompetition(req.defiId());

        Defi d = defiService.trouver(req.defiId());

        String userId = req.userId().trim();

        if ((c.getStatut() != EtatCompetition.OUVERTE
                && c.getStatut() != EtatCompetition.EN_COURS)

                || (d.getStatut() != EtatDefi.PUBLIE
                && d.getStatut() != EtatDefi.EN_COURS)

                || !LocalDateTime.now()
                .isBefore(d.getDateLimite())) {

            throw BusinessException.conflict(
                    "Les inscriptions sont fermees."
            );
        }

        if (repository.existsByDefi_IdAndUserId(
                d.getId(),
                userId)) {

            throw BusinessException.conflict(
                    "Cet etudiant est deja inscrit a ce defi."
            );
        }

        boolean dejaParticipant =
                repository
                        .existsByDefi_Competition_IdAndUserIdAndStatutNot(
                                c.getId(),
                                userId,
                                EtatParticipation.ANNULEE
                        );

        long total = repository.countParticipants(
                c.getId(),
                EtatParticipation.ANNULEE
        );

        if (!dejaParticipant
                && total >= c.getCapaciteMax()) {

            throw BusinessException.conflict(
                    "La capacite maximale est atteinte."
            );
        }

        Participation p = new Participation();

        p.setUserId(userId);

        p.setDefi(d);

        return Ms2Mapper.toDto(repository.save(p));
    }

    // ========================================
    // CONSULTER
    // ========================================

    @Transactional(readOnly = true)
    public ParticipationResponse consulter(Long id) {

        return Ms2Mapper.toDto(trouver(id));
    }

    // ========================================
    // DEMARRER
    // ========================================

    public ParticipationResponse demarrer(Long id) {

        Competition c = verrouillerCompetition(id);

        Participation p = trouver(id);

        Defi d = p.getDefi();

        LocalDateTime now = LocalDateTime.now();

        if (p.getStatut() != EtatParticipation.INSCRITE

                || c.getStatut() != EtatCompetition.EN_COURS

                || d.getStatut() != EtatDefi.EN_COURS

                || now.isBefore(d.getDateDebut())

                || !now.isBefore(d.getDateLimite())) {

            throw BusinessException.conflict(
                    "Cette participation ne peut pas demarrer."
            );
        }

        p.setDateDebut(now);

        p.setStatut(EtatParticipation.EN_COURS);

        return Ms2Mapper.toDto(repository.save(p));
    }

    // ========================================
    // SOUMETTRE
    // ========================================

    public ParticipationResponse soumettre(Long id) {

        Competition c = verrouillerCompetition(id);

        Participation p = trouver(id);

        LocalDateTime now = LocalDateTime.now();

        if (p.getStatut() != EtatParticipation.EN_COURS

                || c.getStatut() != EtatCompetition.EN_COURS

                || p.getDefi().getStatut() != EtatDefi.EN_COURS

                || !now.isBefore(c.getDateFin())

                || p.getDateDebut() == null

                || now.isBefore(p.getDateDebut())) {

            throw BusinessException.conflict(
                    "Soumission non autorisee."
            );
        }

        p.setDateSoumission(now);

        p.setTempsRealisation(
                Duration.between(
                        p.getDateDebut(),
                        now
                ).getSeconds()
        );

        p.setStatut(EtatParticipation.SOUMISE);

        return Ms2Mapper.toDto(repository.save(p));
    }

    // ========================================
    // VALIDATION DU SCORE + RABBITMQ
    // ========================================

    public ParticipationResponse validerScore(
            Long id,
            ValidationScoreRequest req) {

        Competition c = verrouillerCompetition(id);

        Participation p = trouver(id);

        if (p.getStatut() != EtatParticipation.SOUMISE

                || c.getStatut() != EtatCompetition.EN_COURS) {

            throw BusinessException.conflict(
                    "La participation doit etre soumise avant validation."
            );
        }

        BigDecimal max = BigDecimal.valueOf(
                p.getDefi().getPointsMax()
        );

        if (req.score() == null

                || req.score().signum() < 0

                || req.score().compareTo(max) > 0) {

            throw BusinessException.badRequest(
                    "Le score doit etre entre 0 et " + max
            );
        }

        BigDecimal penalite =
                ClassementService.calculerPenalite(

                        p.getDefi().getDateLimite(),

                        p.getDateSoumission(),

                        c.getPenaliteParHeure()
                );

        p.setScore(req.score());

        p.setPenalite(penalite);

        p.setScoreFinal(
                req.score()
                        .subtract(penalite)
                        .max(BigDecimal.ZERO)
        );

        p.setStatut(EtatParticipation.VALIDEE);

        Participation saved = repository.save(p);

        // NOUVEAU : evenement RabbitMQ

        publierChallengeCompleted(saved);

        return Ms2Mapper.toDto(saved);
    }

    // ========================================
    // ANNULER
    // ========================================

    public ParticipationResponse annuler(Long id) {

        verrouillerCompetition(id);

        Participation p = trouver(id);

        if (p.getStatut() != EtatParticipation.INSCRITE

                && p.getStatut() != EtatParticipation.EN_COURS) {

            throw BusinessException.conflict(
                    "Cette participation ne peut plus etre annulee."
            );
        }

        p.setStatut(EtatParticipation.ANNULEE);

        return Ms2Mapper.toDto(repository.save(p));
    }

    // ========================================
    // RECHERCHE, TRI ET PAGINATION
    // ========================================

    @Transactional(readOnly = true)
    public PageResponse<ParticipationResponse> rechercher(

            String userId,

            Long competitionId,

            Long defiId,

            EtatParticipation statut,

            BigDecimal scoreMin,

            BigDecimal scoreMax,

            int page,

            int size,

            String sortBy,

            String direction) {

        if ((scoreMin != null && scoreMin.signum() < 0)

                || (scoreMax != null && scoreMax.signum() < 0)

                || (scoreMin != null
                && scoreMax != null
                && scoreMin.compareTo(scoreMax) > 0)) {

            throw BusinessException.badRequest(
                    "Intervalle de scores invalide."
            );
        }

        var pageable =
                RechercheSpecifications.pagination(

                        page,

                        size,

                        sortBy,

                        direction,

                        Set.of(
                                "id",
                                "userId",
                                "score",
                                "scoreFinal",
                                "dateInscription",
                                "dateSoumission",
                                "tempsRealisation",
                                "statut"
                        )
                );

        var spec =
                RechercheSpecifications.participations(

                        userId,

                        competitionId,

                        defiId,

                        statut,

                        scoreMin,

                        scoreMax
                );

        return PageResponse.from(

                repository.findAll(spec, pageable)
                        .map(Ms2Mapper::toDto)
        );
    }

    // ========================================
    // EVENEMENT RABBITMQ
    // ========================================

    private void publierChallengeCompleted(
            Participation participation) {

        ChallengeCompletedEvent event =
                new ChallengeCompletedEvent(

                        UUID.randomUUID().toString(),

                        "ChallengeCompleted",

                        1,

                        participation.getDefi()
                                .getCompetition().getId(),

                        participation.getDefi().getId(),

                        participation.getId(),

                        participation.getUserId(),

                        participation.getScore(),

                        participation.getPenalite(),

                        participation.getScoreFinal(),

                        participation.getDefi().getPointsMax(),

                        Instant.now().toString()
                );

        eventPublisher.publishEvent(event);
    }

    // ========================================
    // METHODES INTERNES
    // ========================================

    private Participation trouver(Long id) {

        return repository.findById(id)

                .orElseThrow(() ->
                        BusinessException.notFound(
                                "Participation introuvable : " + id
                        )
                );
    }

    private Competition verrouillerCompetition(
            Long participationId) {

        Long competitionId =
                repository.findCompetitionId(participationId)

                        .orElseThrow(() ->
                                BusinessException.notFound(
                                        "Participation introuvable."
                                )
                        );

        return competitionService.verrouiller(competitionId);
    }
}