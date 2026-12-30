package com.skillforge.competitions.services;

import com.skillforge.competitions.dto.Dtos.*;
import com.skillforge.competitions.entities.*;
import com.skillforge.competitions.exceptions.BusinessException;
import com.skillforge.competitions.mappers.Ms2Mapper;
import com.skillforge.competitions.repositories.*;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class PlanificationService {

    private final CompetitionService competitionService;
    private final DefiRepository defiRepository;
    private final ParticipationRepository participationRepository;

    private static class Slot {

        final int numero;
        final LocalDateTime debut;
        final LocalDateTime fin;

        int charge = 0;

        final List<Defi> defis = new ArrayList<>();

        Slot(int numero, LocalDateTime debut, LocalDateTime fin) {
            this.numero = numero;
            this.debut = debut;
            this.fin = fin;
        }
    }

    public PlanificationResponse generer(
            Long competitionId,
            GenerationManchesRequest req) {

        Competition c =
                competitionService.verrouiller(competitionId);

        competitionService.verifierStructureModifiable(c);

        if (participationRepository
                .existsByDefi_Competition_Id(competitionId)) {

            throw BusinessException.conflict(
                    "Impossible de replanifier apres une inscription."
            );
        }

        List<Defi> defis = new ArrayList<>(
                defiRepository
                        .findByCompetition_IdOrderByIdAsc(competitionId)
        );

        int n = req.nombreManches();
        int max = req.maxDefisParManche();

        if (defis.isEmpty() || n > defis.size()
                || defis.size() > (long) n * max) {

            throw BusinessException.badRequest(
                    "Nombre de manches ou capacite incompatible."
            );
        }

        List<Slot> slots = creerCreneaux(c, n);

        // 1. Defis les plus difficiles en premier.

        defis.sort(
                Comparator.comparingInt(
                                (Defi d) -> d.getDifficulte().getPoids()
                        ).reversed()
                        .thenComparing(
                                Comparator.comparingInt(
                                        (Defi d) -> d.getPointsMax()
                                ).reversed()
                        )
                        .thenComparing(Defi::getId)
        );

        // 2. Affectation a la manche la moins chargee.

        for (Defi d : defis) {

            Slot slot = slots.stream()

                    .filter(s -> s.defis.size() < max)

                    .filter(s ->
                            d.getDateDebut().isBefore(s.fin)
                                    && d.getDateLimite().isAfter(s.debut)
                    )

                    .min(
                            Comparator.comparingInt(
                                            (Slot s) -> s.charge
                                    )
                                    .thenComparingInt(s -> s.defis.size())
                                    .thenComparingInt(s -> s.numero)
                    )

                    .orElseThrow(() ->
                            BusinessException.conflict(
                                    "Aucune manche admissible trouvee pour "
                                            + d.getTitre()
                            ));

            slot.defis.add(d);
            slot.charge += d.getDifficulte().getPoids();
        }

        if (slots.stream().anyMatch(s -> s.defis.isEmpty())) {

            throw BusinessException.conflict(
                    "La planification n'a pas trouve de repartition "
                            + "avec toutes les manches occupees."
            );
        }

        // 3. Mise a jour transactionnelle des defis.

        for (Slot s : slots) {

            for (Defi d : s.defis) {

                d.setManche(s.numero);

                // Intersection entre les dates initiales et la manche.
                if (d.getDateDebut().isBefore(s.debut)) {
                    d.setDateDebut(s.debut);
                }

                if (d.getDateLimite().isAfter(s.fin)) {
                    d.setDateLimite(s.fin);
                }
            }
        }

        c.setNombreManches(n);

        defiRepository.saveAll(defis);

        return construireReponse(c, slots);
    }

    @Transactional(readOnly = true)
    public PlanificationResponse consulter(Long competitionId) {

        Competition c =
                competitionService.trouver(competitionId);

        if (c.getNombreManches() == 0) {

            return new PlanificationResponse(
                    competitionId, 0, 0, 0, List.of()
            );
        }

        List<Slot> slots =
                creerCreneaux(c, c.getNombreManches());

        List<Defi> defis = defiRepository
                .findByCompetition_IdOrderByIdAsc(competitionId);

        for (Defi d : defis) {

            if (d.getManche() == null
                    || d.getManche() < 1
                    || d.getManche() > slots.size()) {

                throw BusinessException.conflict(
                        "Planification incoherente."
                );
            }

            Slot s = slots.get(d.getManche() - 1);

            s.defis.add(d);
            s.charge += d.getDifficulte().getPoids();
        }

        return construireReponse(c, slots);
    }

    private List<Slot> creerCreneaux(Competition c, int n) {

        Duration duree = Duration.between(
                c.getDateDebut(),
                c.getDateFin()
        );

        if (duree.getSeconds() < n) {

            throw BusinessException.badRequest(
                    "Duree insuffisante pour creer les manches."
            );
        }

        Duration parManche = duree.dividedBy(n);

        List<Slot> slots = new ArrayList<>();

        for (int i = 0; i < n; i++) {

            LocalDateTime debut =
                    c.getDateDebut().plus(parManche.multipliedBy(i));

            LocalDateTime fin = i == n - 1
                    ? c.getDateFin()
                    : c.getDateDebut().plus(
                    parManche.multipliedBy(i + 1)
            );

            slots.add(new Slot(i + 1, debut, fin));
        }

        return slots;
    }

    private PlanificationResponse construireReponse(
            Competition c,
            List<Slot> slots) {

        List<MancheResponse> resultats = new ArrayList<>();

        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        int totalDefis = 0;

        for (Slot s : slots) {

            min = Math.min(min, s.charge);
            max = Math.max(max, s.charge);

            totalDefis += s.defis.size();

            long points = s.defis.stream()
                    .mapToLong(Defi::getPointsMax)
                    .sum();

            resultats.add(
                    new MancheResponse(
                            s.numero,
                            s.debut,
                            s.fin,
                            s.defis.size(),
                            s.charge,
                            points,
                            s.defis.stream()
                                    .map(Ms2Mapper::toDto)
                                    .toList()
                    )
            );
        }

        return new PlanificationResponse(
                c.getId(),
                slots.size(),
                totalDefis,
                slots.isEmpty() ? 0 : max - min,
                resultats
        );
    }
}