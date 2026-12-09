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
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class CompetitionService {

    private final CompetitionRepository repository;
    private final DefiRepository defiRepository;
    private final ParticipationRepository participationRepository;

    public CompetitionResponse creer(CompetitionRequest req) {

        verifierDates(req.dateDebut(), req.dateFin());

        Competition c = new Competition();

        c.setTitre(req.titre().trim());
        c.setDescription(req.description());
        c.setFormat(req.format());
        c.setDateDebut(req.dateDebut());
        c.setDateFin(req.dateFin());
        c.setCapaciteMax(req.capaciteMax());

        if (req.penaliteParHeure() != null) {
            c.setPenaliteParHeure(req.penaliteParHeure());
        }

        return Ms2Mapper.toDto(repository.save(c));
    }

    @Transactional(readOnly = true)
    public CompetitionResponse consulter(Long id) {

        return Ms2Mapper.toDto(trouver(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<CompetitionResponse> rechercher(
            String keyword,
            EtatCompetition statut,
            FormatCompetition format,
            LocalDateTime dateDebut,
            LocalDateTime dateFin,
            int page,
            int size,
            String sortBy,
            String direction) {

        if (dateDebut != null && dateFin != null
                && dateDebut.isAfter(dateFin)) {

            throw BusinessException.badRequest(
                    "Periode de recherche invalide."
            );
        }

        var pageable = RechercheSpecifications.pagination(
                page, size, sortBy, direction,
                Set.of("id", "titre", "dateDebut", "dateFin",
                        "statut", "capaciteMax", "createdAt")
        );

        var spec = RechercheSpecifications.competitions(
                keyword, statut, format, dateDebut, dateFin
        );

        return PageResponse.from(
                repository.findAll(spec, pageable)
                        .map(Ms2Mapper::toDto)
        );
    }

    public CompetitionResponse modifier(
            Long id,
            CompetitionPatch req) {

        Competition c = verrouiller(id);

        verifierStructureModifiable(c);

        LocalDateTime debut = req.dateDebut() != null
                ? req.dateDebut() : c.getDateDebut();

        LocalDateTime fin = req.dateFin() != null
                ? req.dateFin() : c.getDateFin();

        verifierDates(debut, fin);

        for (Defi d : defiRepository
                .findByCompetition_IdOrderByIdAsc(id)) {

            if (d.getDateDebut().isBefore(debut)
                    || d.getDateLimite().isAfter(fin)) {

                throw BusinessException.conflict(
                        "Un defi depasse la nouvelle periode."
                );
            }
        }

        if (!debut.equals(c.getDateDebut())
                || !fin.equals(c.getDateFin())) {

            invaliderPlanification(c);
        }

        if (req.titre() != null) {

            if (req.titre().isBlank()) {
                throw BusinessException.badRequest(
                        "Le titre est obligatoire."
                );
            }

            c.setTitre(req.titre().trim());
        }

        if (req.description() != null)
            c.setDescription(req.description());

        if (req.format() != null)
            c.setFormat(req.format());

        if (req.capaciteMax() != null)
            c.setCapaciteMax(req.capaciteMax());

        if (req.penaliteParHeure() != null)
            c.setPenaliteParHeure(req.penaliteParHeure());

        c.setDateDebut(debut);
        c.setDateFin(fin);

        return Ms2Mapper.toDto(repository.save(c));
    }

    public void supprimer(Long id) {

        Competition c = verrouiller(id);

        if (c.getStatut() != EtatCompetition.BROUILLON
                || defiRepository.existsByCompetition_Id(id)) {

            throw BusinessException.conflict(
                    "Supprimer uniquement un brouillon sans defi."
            );
        }

        repository.delete(c);
    }

    public CompetitionResponse ouvrir(Long id) {

        Competition c = verrouiller(id);

        verifierEtat(c, EtatCompetition.BROUILLON);

        if (c.getFormat() != FormatCompetition.INDIVIDUEL) {
            throw BusinessException.conflict(
                    "Le format equipe n'est pas encore disponible."
            );
        }

        List<Defi> defis =
                defiRepository.findByCompetition_IdOrderByIdAsc(id);

        if (defis.isEmpty() || c.getNombreManches() < 1
                || defis.stream().anyMatch(d ->
                d.getStatut() != EtatDefi.PUBLIE
                        || d.getManche() == null)) {

            throw BusinessException.conflict(
                    "Planifier et publier tous les defis avant ouverture."
            );
        }

        if (!LocalDateTime.now().isBefore(c.getDateFin())) {
            throw BusinessException.conflict(
                    "La competition a deja expire."
            );
        }

        c.setStatut(EtatCompetition.OUVERTE);

        return Ms2Mapper.toDto(repository.save(c));
    }

    public CompetitionResponse demarrer(Long id) {

        Competition c = verrouiller(id);

        verifierEtat(c, EtatCompetition.OUVERTE);

        LocalDateTime now = LocalDateTime.now();

        if (now.isBefore(c.getDateDebut())
                || !now.isBefore(c.getDateFin())) {

            throw BusinessException.conflict(
                    "Demarrage en dehors de la periode autorisee."
            );
        }

        c.setStatut(EtatCompetition.EN_COURS);

        return Ms2Mapper.toDto(repository.save(c));
    }

    public CompetitionResponse terminer(Long id) {

        Competition c = verrouiller(id);

        verifierEtat(c, EtatCompetition.EN_COURS);

        if (LocalDateTime.now().isBefore(c.getDateFin())) {

            throw BusinessException.conflict(
                    "La periode de competition n'est pas terminee."
            );
        }

        boolean defisNonTermines = defiRepository
                .findByCompetition_IdOrderByIdAsc(id)
                .stream()
                .anyMatch(d ->
                        d.getStatut() != EtatDefi.TERMINE
                                && d.getStatut() != EtatDefi.ANNULE
                );

        if (defisNonTermines
                || participationRepository
                .existsByDefi_Competition_IdAndStatut(
                        id, EtatParticipation.SOUMISE)) {

            throw BusinessException.conflict(
                    "Cloturer les defis et valider les scores restants."
            );
        }

        c.setStatut(EtatCompetition.TERMINEE);

        return Ms2Mapper.toDto(repository.save(c));
    }

    public CompetitionResponse annuler(Long id) {

        Competition c = verrouiller(id);

        if (c.getStatut() != EtatCompetition.BROUILLON
                && c.getStatut() != EtatCompetition.OUVERTE) {

            throw BusinessException.conflict(
                    "Cette competition ne peut plus etre annulee."
            );
        }

        defiRepository.findByCompetition_IdOrderByIdAsc(id)
                .forEach(d -> d.setStatut(EtatDefi.ANNULE));

        participationRepository.findByDefi_Competition_Id(id)
                .forEach(p -> p.setStatut(EtatParticipation.ANNULEE));

        c.setStatut(EtatCompetition.ANNULEE);

        return Ms2Mapper.toDto(repository.save(c));
    }

    // Methodes internes partagees par les services MS2

    Competition trouver(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        BusinessException.notFound(
                                "Competition introuvable : " + id
                        ));
    }

    Competition verrouiller(Long id) {

        return repository.findLockedById(id)
                .orElseThrow(() ->
                        BusinessException.notFound(
                                "Competition introuvable : " + id
                        ));
    }

    void verifierStructureModifiable(Competition c) {

        verifierEtat(c, EtatCompetition.BROUILLON);

        boolean publie = defiRepository
                .findByCompetition_IdOrderByIdAsc(c.getId())
                .stream()
                .anyMatch(d -> d.getStatut() != EtatDefi.BROUILLON);

        if (publie) {
            throw BusinessException.conflict(
                    "La structure est figee apres publication d'un defi."
            );
        }
    }

    void invaliderPlanification(Competition c) {

        if (c.getNombreManches() > 0) {

            defiRepository
                    .findByCompetition_IdOrderByIdAsc(c.getId())
                    .forEach(d -> d.setManche(null));

            c.setNombreManches(0);
        }
    }

    private void verifierEtat(
            Competition c,
            EtatCompetition attendu) {

        if (c.getStatut() != attendu) {
            throw BusinessException.conflict(
                    "Etat attendu : " + attendu
                            + ", etat actuel : " + c.getStatut()
            );
        }
    }

    private void verifierDates(
            LocalDateTime debut,
            LocalDateTime fin) {

        if (debut == null || fin == null || !fin.isAfter(debut)) {

            throw BusinessException.badRequest(
                    "La date de fin doit etre apres la date de debut."
            );
        }
    }
}