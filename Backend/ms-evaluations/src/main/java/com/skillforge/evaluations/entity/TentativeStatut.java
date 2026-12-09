package com.skillforge.evaluations.entity;

/**
 * Statut d'une tentative d'évaluation par un étudiant.
 * EN_COURS : l'étudiant a commencé mais pas encore soumis.
 * CORRIGEE : les réponses ont été corrigées, score calculé.
 * VALIDEE : le score est >= scoreMinimum de l'évaluation.
 */
public enum TentativeStatut {
    EN_COURS,
    CORRIGEE,
    VALIDEE
}
