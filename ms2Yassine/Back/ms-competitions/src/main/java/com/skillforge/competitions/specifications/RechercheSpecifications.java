package com.skillforge.competitions.specifications;

import com.skillforge.competitions.entities.*;
import com.skillforge.competitions.enums.*;
import com.skillforge.competitions.exceptions.BusinessException;

import jakarta.persistence.criteria.Path;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

public final class RechercheSpecifications {

    private RechercheSpecifications() {
    }

    public static Specification<Competition> competitions(
            String keyword,
            EtatCompetition statut,
            FormatCompetition format,
            LocalDateTime dateDebut,
            LocalDateTime dateFin) {

        Specification<Competition> spec =
                contient("titre", keyword);

        return spec
                .and(egal("statut", statut))
                .and(egal("format", format))
                .and(RechercheSpecifications.<Competition, LocalDateTime>
                        minimum("dateDebut", dateDebut))
                .and(RechercheSpecifications.<Competition, LocalDateTime>
                        maximum("dateFin", dateFin));
    }

    public static Specification<Defi> defis(
            String keyword,
            Long competitionId,
            Difficulte difficulte,
            EtatDefi statut,
            Integer manche,
            Integer pointsMin,
            Integer pointsMax) {

        Specification<Defi> spec = contient("titre", keyword);

        return spec
                .and(egal("competition.id", competitionId))
                .and(egal("difficulte", difficulte))
                .and(egal("statut", statut))
                .and(egal("manche", manche))
                .and(RechercheSpecifications.<Defi, Integer>
                        minimum("pointsMax", pointsMin))
                .and(RechercheSpecifications.<Defi, Integer>
                        maximum("pointsMax", pointsMax));
    }

    public static Specification<Participation> participations(
            String userId,
            Long competitionId,
            Long defiId,
            EtatParticipation statut,
            BigDecimal scoreMin,
            BigDecimal scoreMax) {

        Specification<Participation> spec =
                egal("userId", userId);

        return spec
                .and(egal("defi.competition.id", competitionId))
                .and(egal("defi.id", defiId))
                .and(egal("statut", statut))
                .and(RechercheSpecifications.<Participation, BigDecimal>
                        minimum("scoreFinal", scoreMin))
                .and(RechercheSpecifications.<Participation, BigDecimal>
                        maximum("scoreFinal", scoreMax));
    }

    private static <T> Specification<T> contient(
            String field,
            String value) {

        return (root, query, cb) -> {

            if (value == null || value.isBlank()) {
                return cb.conjunction();
            }

            String keyword = value.trim()
                    .toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");

            return cb.like(
                    cb.lower(root.<String>get(field)),
                    "%" + keyword + "%",
                    '\\'
            );
        };
    }

    private static Path<?> chemin(Path<?> root, String field) {

        Path<?> path = root;

        for (String part : field.split("\\.")) {
            path = path.get(part);
        }

        return path;
    }

    private static <T> Specification<T> egal(
            String field,
            Object value) {

        return (root, query, cb) -> value == null
                ? cb.conjunction()
                : cb.equal(chemin(root, field), value);
    }

    private static <T, V extends Comparable<? super V>>
    Specification<T> minimum(String field, V value) {

        return (root, query, cb) -> value == null
                ? cb.conjunction()
                : cb.greaterThanOrEqualTo(root.<V>get(field), value);
    }

    private static <T, V extends Comparable<? super V>>
    Specification<T> maximum(String field, V value) {

        return (root, query, cb) -> value == null
                ? cb.conjunction()
                : cb.lessThanOrEqualTo(root.<V>get(field), value);
    }

    public static Pageable pagination(
            int page,
            int size,
            String sortBy,
            String direction,
            Set<String> allowedFields) {

        if (page < 0 || size < 1 || size > 100) {
            throw BusinessException.badRequest(
                    "Page >= 0 et size entre 1 et 100."
            );
        }

        if (!allowedFields.contains(sortBy)) {
            throw BusinessException.badRequest(
                    "Champ de tri non autorise : " + sortBy
            );
        }

        if (!"asc".equalsIgnoreCase(direction)
                && !"desc".equalsIgnoreCase(direction)) {

            throw BusinessException.badRequest(
                    "Direction de tri invalide."
            );
        }

        Sort sort = Sort.by(
                Sort.Direction.fromString(direction),
                sortBy
        );

        if (!"id".equals(sortBy)) {
            sort = sort.and(Sort.by("id"));
        }

        return PageRequest.of(page, size, sort);
    }
}