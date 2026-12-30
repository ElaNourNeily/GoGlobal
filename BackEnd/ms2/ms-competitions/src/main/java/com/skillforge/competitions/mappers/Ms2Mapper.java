package com.skillforge.competitions.mappers;

import com.skillforge.competitions.dto.Dtos.*;
import com.skillforge.competitions.entities.*;

public final class Ms2Mapper {

    private Ms2Mapper() {
    }

    public static CompetitionResponse toDto(Competition c) {

        return new CompetitionResponse(
                c.getId(),
                c.getTitre(),
                c.getDescription(),
                c.getFormat(),
                c.getStatut(),
                c.getDateDebut(),
                c.getDateFin(),
                c.getCapaciteMax(),
                c.getNombreManches(),
                c.getPenaliteParHeure()
        );
    }

    public static DefiResponse toDto(Defi d) {

        return new DefiResponse(
                d.getId(),
                d.getTitre(),
                d.getDescription(),
                d.getEvaluationRef(),
                d.getPointsMax(),
                d.getManche(),
                d.getDifficulte(),
                d.getStatut(),
                d.getDateDebut(),
                d.getDateLimite(),
                d.getCompetition().getId()
        );
    }

    public static ParticipationResponse toDto(Participation p) {

        return new ParticipationResponse(
                p.getId(),
                p.getUserId(),
                p.getStatut(),
                p.getScore(),
                p.getPenalite(),
                p.getScoreFinal(),
                p.getDateInscription(),
                p.getDateDebut(),
                p.getDateSoumission(),
                p.getTempsRealisation(),
                p.getDefi().getId()
        );
    }
}