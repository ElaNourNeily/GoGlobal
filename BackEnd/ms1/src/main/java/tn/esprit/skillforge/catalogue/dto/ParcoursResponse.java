package tn.esprit.skillforge.catalogue.dto;

import tn.esprit.skillforge.catalogue.domain.EtatFormation;

import java.util.List;
import java.util.UUID;

/** Ordre d'apprentissage recommandé (tri topologique du graphe des prérequis). */
public record ParcoursResponse(UUID formationId, List<Etape> etapes) {

    public record Etape(int position, UUID formationId, String titre, EtatFormation statut) { }
}
