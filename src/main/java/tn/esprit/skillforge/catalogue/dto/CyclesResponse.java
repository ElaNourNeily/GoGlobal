package tn.esprit.skillforge.catalogue.dto;

import java.util.List;

/** Résultat de la vérification globale d'intégrité du graphe des prérequis. */
public record CyclesResponse(boolean acyclique, List<String> cycle) {
}
