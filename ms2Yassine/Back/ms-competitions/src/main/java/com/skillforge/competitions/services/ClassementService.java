package com.skillforge.competitions.services;

import com.skillforge.competitions.dto.Dtos.ClassementResponse;
import com.skillforge.competitions.entities.Competition;
import com.skillforge.competitions.enums.EtatParticipation;
import com.skillforge.competitions.exceptions.BusinessException;
import com.skillforge.competitions.repositories.ParticipationRepository;
import com.skillforge.competitions.repositories.ParticipationRepository.LigneClassement;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClassementService {

    private final ParticipationRepository repository;
    private final CompetitionService competitionService;
    private final DefiService defiService;

    public static BigDecimal calculerPenalite(
            LocalDateTime dateLimite,
            LocalDateTime dateSoumission,
            BigDecimal penaliteParHeure) {

        if (!dateSoumission.isAfter(dateLimite)) {

            return BigDecimal.ZERO.setScale(2);
        }

        Duration retard =
                Duration.between(dateLimite, dateSoumission);

        long heures = retard.toHours();

        // Chaque heure commencee est comptabilisee.
        if (!retard.minusHours(heures).isZero()) {
            heures++;
        }

        return penaliteParHeure
                .multiply(BigDecimal.valueOf(heures))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public List<ClassementResponse> classement(
            Long competitionId,
            Integer manche,
            Long defiId) {

        Competition c =
                competitionService.trouver(competitionId);

        if (manche != null
                && (manche < 1 || manche > c.getNombreManches())) {

            throw BusinessException.badRequest(
                    "Numero de manche invalide."
            );
        }

        if (defiId != null
                && !defiService.trouver(defiId)
                .getCompetition().getId()
                .equals(competitionId)) {

            throw BusinessException.badRequest(
                    "Le defi n'appartient pas a cette competition."
            );
        }

        List<LigneClassement> lignes = new ArrayList<>(
                repository.calculerClassement(
                        competitionId,
                        EtatParticipation.VALIDEE,
                        manche,
                        defiId
                )
        );

        Comparator<LigneClassement> criteresMetier =

                Comparator.comparing(
                                LigneClassement::getScoreFinalTotal,
                                Comparator.reverseOrder()
                        )

                        .thenComparing(
                                LigneClassement::getNombreDefisValides,
                                Comparator.reverseOrder()
                        )

                        .thenComparing(
                                LigneClassement::getTempsTotal
                        );

        lignes.sort(
                criteresMetier.thenComparing(
                        LigneClassement::getUserId
                )
        );

        List<ClassementResponse> resultats = new ArrayList<>();

        LigneClassement precedent = null;

        int rang = 0;

        for (int i = 0; i < lignes.size(); i++) {

            LigneClassement ligne = lignes.get(i);

            // Meme rang lorsque les trois criteres sont identiques.
            if (precedent == null
                    || criteresMetier.compare(precedent, ligne) != 0) {

                rang = i + 1;
            }

            resultats.add(
                    new ClassementResponse(
                            rang,
                            ligne.getUserId(),
                            ligne.getNombreDefisValides(),
                            ligne.getScoreBrutTotal(),
                            ligne.getPenaliteTotale(),
                            ligne.getScoreFinalTotal(),
                            ligne.getTempsTotal()
                    )
            );

            precedent = ligne;
        }

        return resultats;
    }

    public List<ClassementResponse> top3(Long competitionId) {

        return classement(competitionId, null, null)
                .stream()
                .filter(c -> c.rang() <= 3)
                .toList();
    }

    public ClassementResponse rangEtudiant(
            Long competitionId,
            String userId) {

        return classement(competitionId, null, null)
                .stream()
                .filter(c -> c.userId().equals(userId))
                .findFirst()
                .orElseThrow(() ->
                        BusinessException.notFound(
                                "Etudiant absent du classement."
                        ));
    }

    public List<ClassementResponse> classementDefi(Long defiId) {

        Long competitionId = defiService.trouver(defiId)
                .getCompetition().getId();

        return classement(competitionId, null, defiId);
    }
}