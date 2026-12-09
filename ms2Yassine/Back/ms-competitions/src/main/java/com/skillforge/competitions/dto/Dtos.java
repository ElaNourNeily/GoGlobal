package com.skillforge.competitions.dto;

import com.skillforge.competitions.enums.*;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {

    private Dtos() {
    }

    // ================= COMPETITION =================

    public record CompetitionRequest(

            @NotBlank @Size(max = 150)
            String titre,

            @Size(max = 2000)
            String description,

            @NotNull
            FormatCompetition format,

            @NotNull
            LocalDateTime dateDebut,

            @NotNull
            LocalDateTime dateFin,

            @NotNull @Positive
            Integer capaciteMax,

            @DecimalMin("0") @Digits(integer = 10, fraction = 2)
            BigDecimal penaliteParHeure
    ) {}

    public record CompetitionPatch(

            @Size(min = 1, max = 150)
            String titre,

            @Size(max = 2000)
            String description,

            FormatCompetition format,

            LocalDateTime dateDebut,

            LocalDateTime dateFin,

            @Positive
            Integer capaciteMax,

            @DecimalMin("0") @Digits(integer = 10, fraction = 2)
            BigDecimal penaliteParHeure
    ) {}

    public record CompetitionResponse(
            Long id,
            String titre,
            String description,
            FormatCompetition format,
            EtatCompetition statut,
            LocalDateTime dateDebut,
            LocalDateTime dateFin,
            Integer capaciteMax,
            Integer nombreManches,
            BigDecimal penaliteParHeure
    ) {}

    // ================= DEFI =================

    public record DefiRequest(

            @NotBlank @Size(max = 150)
            String titre,

            @Size(max = 2000)
            String description,

            @Size(max = 255)
            String evaluationRef,

            @NotNull @Positive
            @Max(1000000)
            Integer pointsMax,

            @NotNull
            Difficulte difficulte,

            @NotNull
            LocalDateTime dateDebut,

            @NotNull
            LocalDateTime dateLimite,

            @NotNull @Positive
            Long competitionId
    ) {}

    public record DefiPatch(

            @Size(min = 1, max = 150)
            String titre,

            @Size(max = 2000)
            String description,

            @Size(max = 255)
            String evaluationRef,

            @Positive @Max(1000000)
            Integer pointsMax,

            Difficulte difficulte,

            LocalDateTime dateDebut,

            LocalDateTime dateLimite
    ) {}

    public record DefiResponse(
            Long id,
            String titre,
            String description,
            String evaluationRef,
            Integer pointsMax,
            Integer manche,
            Difficulte difficulte,
            EtatDefi statut,
            LocalDateTime dateDebut,
            LocalDateTime dateLimite,
            Long competitionId
    ) {}

    // ================= PARTICIPATION =================

    public record ParticipationRequest(

            @NotBlank @Size(max = 255)
            String userId,

            @NotNull @Positive
            Long defiId
    ) {}

    public record ValidationScoreRequest(

            @NotNull
            @DecimalMin("0")
            @Digits(integer = 8, fraction = 2)
            BigDecimal score
    ) {}

    public record ParticipationResponse(
            Long id,
            String userId,
            EtatParticipation statut,
            BigDecimal score,
            BigDecimal penalite,
            BigDecimal scoreFinal,
            LocalDateTime dateInscription,
            LocalDateTime dateDebut,
            LocalDateTime dateSoumission,
            Long tempsRealisation,
            Long defiId
    ) {}

    // ================= PLANIFICATION =================

    public record GenerationManchesRequest(

            @NotNull @Min(1) @Max(100)
            Integer nombreManches,

            @NotNull @Min(1) @Max(100)
            Integer maxDefisParManche
    ) {}

    public record MancheResponse(
            int numero,
            LocalDateTime dateDebut,
            LocalDateTime dateFin,
            int nombreDefis,
            int charge,
            long totalPoints,
            List<DefiResponse> defis
    ) {}

    public record PlanificationResponse(
            Long competitionId,
            int nombreManches,
            int totalDefis,
            int ecartCharge,
            List<MancheResponse> manches
    ) {}

    // ================= CLASSEMENT =================

    public record ClassementResponse(
            int rang,
            String userId,
            long nombreDefisValides,
            BigDecimal scoreBrutTotal,
            BigDecimal penaliteTotale,
            BigDecimal scoreFinalTotal,
            long tempsTotal
    ) {}

    // ================= PAGINATION =================

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last
    ) {
        public static <T> PageResponse<T> from(Page<T> page) {

            return new PageResponse<>(
                    page.getContent(),
                    page.getNumber(),
                    page.getSize(),
                    page.getTotalElements(),
                    page.getTotalPages(),
                    page.isFirst(),
                    page.isLast()
            );
        }
    }
}