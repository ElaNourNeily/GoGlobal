package com.skillforge.competitions.services;

import com.skillforge.competitions.dto.Dtos.*;
import com.skillforge.competitions.entities.*;
import com.skillforge.competitions.enums.*;
import com.skillforge.competitions.exceptions.BusinessException;
import com.skillforge.competitions.mappers.Ms2Mapper;
import com.skillforge.competitions.repositories.*;
import com.skillforge.competitions.specifications.RechercheSpecifications;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class DefiService {

    private final DefiRepository repository;
    private final CompetitionService competitionService;
    private final ParticipationRepository participationRepository;
    private final EvaluationVerifier evaluationVerifier;

    public DefiResponse creer(DefiRequest req) {

        Competition c =
                competitionService.verrouiller(req.competitionId());

        competitionService.verifierStructureModifiable(c);

        verifierDates(c, req.dateDebut(), req.dateLimite());

        competitionService.invaliderPlanification(c);

        Defi d = new Defi();

        d.setTitre(req.titre().trim());
        d.setDescription(req.description());
        d.setEvaluationRef(req.evaluationRef());
        d.setPointsMax(req.pointsMax());
        d.setDifficulte(req.difficulte());
        d.setDateDebut(req.dateDebut());
        d.setDateLimite(req.dateLimite());
        d.setCompetition(c);

        return Ms2Mapper.toDto(repository.save(d));
    }

    @Transactional(readOnly = true)
    public DefiResponse consulter(Long id) {

        return Ms2Mapper.toDto(trouver(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<DefiResponse> rechercher(
            String keyword,
            Long competitionId,
            Difficulte difficulte,
            EtatDefi statut,
            Integer manche,
            Integer pointsMin,
            Integer pointsMax,
            int page,
            int size,
            String sortBy,
            String direction) {

        if ((pointsMin != null && pointsMin < 0)
                || (pointsMax != null && pointsMax < 0)
                || (manche != null && manche < 1)
                || (pointsMin != null && pointsMax != null
                && pointsMin > pointsMax)) {

            throw BusinessException.badRequest("Filtres invalides.");
        }

        var pageable = RechercheSpecifications.pagination(
                page, size, sortBy, direction,
                Set.of("id", "titre", "pointsMax", "manche",
                        "difficulte", "dateDebut", "dateLimite", "statut")
        );

        var spec = RechercheSpecifications.defis(
                keyword, competitionId, difficulte,
                statut, manche, pointsMin, pointsMax
        );

        return PageResponse.from(
                repository.findAll(spec, pageable)
                        .map(Ms2Mapper::toDto)
        );
    }

    public DefiResponse modifier(Long id, DefiPatch req) {

        Competition c = verrouillerCompetition(id);
        Defi d = trouver(id);

        competitionService.verifierStructureModifiable(c);

        LocalDateTime debut = req.dateDebut() != null
                ? req.dateDebut() : d.getDateDebut();

        LocalDateTime limite = req.dateLimite() != null
                ? req.dateLimite() : d.getDateLimite();

        verifierDates(c, debut, limite);

        competitionService.invaliderPlanification(c);

        if (req.titre() != null) {

            if (req.titre().isBlank()) {
                throw BusinessException.badRequest(
                        "Le titre ne peut pas etre vide."
                );
            }

            d.setTitre(req.titre().trim());
        }

        if (req.description() != null)
            d.setDescription(req.description());

        if (req.evaluationRef() != null)
            d.setEvaluationRef(req.evaluationRef());

        if (req.pointsMax() != null)
            d.setPointsMax(req.pointsMax());

        if (req.difficulte() != null)
            d.setDifficulte(req.difficulte());

        d.setDateDebut(debut);
        d.setDateLimite(limite);

        return Ms2Mapper.toDto(repository.save(d));
    }

    public void supprimer(Long id) {

        Competition c = verrouillerCompetition(id);
        Defi d = trouver(id);

        competitionService.verifierStructureModifiable(c);

        if (participationRepository.existsByDefi_Id(id)) {
            throw BusinessException.conflict(
                    "Ce defi possede des participations."
            );
        }

        competitionService.invaliderPlanification(c);

        repository.delete(d);
    }

    public DefiResponse publier(Long id) {

        Competition c = verrouillerCompetition(id);
        Defi d = trouver(id);

        if (c.getStatut() != EtatCompetition.BROUILLON
                || d.getStatut() != EtatDefi.BROUILLON
                || d.getManche() == null) {

            throw BusinessException.conflict(
                    "Planifier le defi avant publication."
            );
        }

        evaluationVerifier.requirePublished(d.getEvaluationRef());

        d.setStatut(EtatDefi.PUBLIE);

        return Ms2Mapper.toDto(repository.save(d));
    }

    public DefiResponse demarrer(Long id) {

        Competition c = verrouillerCompetition(id);
        Defi d = trouver(id);

        LocalDateTime now = LocalDateTime.now();

        if (c.getStatut() != EtatCompetition.EN_COURS
                || d.getStatut() != EtatDefi.PUBLIE
                || now.isBefore(d.getDateDebut())
                || !now.isBefore(d.getDateLimite())) {

            throw BusinessException.conflict(
                    "Le defi ne peut pas encore etre demarre."
            );
        }

        d.setStatut(EtatDefi.EN_COURS);

        return Ms2Mapper.toDto(repository.save(d));
    }

    public DefiResponse terminer(Long id) {

        Competition c = verrouillerCompetition(id);
        Defi d = trouver(id);

        if (c.getStatut() != EtatCompetition.EN_COURS
                || LocalDateTime.now().isBefore(c.getDateFin())
                || (d.getStatut() != EtatDefi.EN_COURS
                && d.getStatut() != EtatDefi.PUBLIE)) {

            throw BusinessException.conflict(
                    "Le defi ne peut pas encore etre cloture."
            );
        }

        // Les participations non soumises sont annulees.
        participationRepository.findByDefi_Id(id)
                .forEach(p -> {

                    if (p.getStatut() == EtatParticipation.INSCRITE
                            || p.getStatut() == EtatParticipation.EN_COURS) {

                        p.setStatut(EtatParticipation.ANNULEE);
                    }
                });

        d.setStatut(EtatDefi.TERMINE);

        return Ms2Mapper.toDto(repository.save(d));
    }

    Defi trouver(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        BusinessException.notFound(
                                "Defi introuvable : " + id
                        ));
    }

    Competition verrouillerCompetition(Long defiId) {

        Long competitionId = repository.findCompetitionId(defiId)
                .orElseThrow(() ->
                        BusinessException.notFound(
                                "Defi introuvable : " + defiId
                        ));

        return competitionService.verrouiller(competitionId);
    }

    private void verifierDates(
            Competition c,
            LocalDateTime debut,
            LocalDateTime limite) {

        if (debut == null || limite == null
                || !limite.isAfter(debut)
                || debut.isBefore(c.getDateDebut())
                || limite.isAfter(c.getDateFin())) {

            throw BusinessException.badRequest(
                    "Les dates du defi doivent respecter la competition."
            );
        }
    }
}
