package com.skillforge.evaluations.entity;

/**
 * Statut du cycle de vie d'une évaluation.
 * BROUILLON : en cours de création, pas encore publiée.
 * PUBLIEE : accessible aux étudiants.
 * ARCHIVEE : plus utilisée, conservée pour historique.
 */
public enum EvaluationStatut {
    BROUILLON,
    PUBLIEE,
    ARCHIVEE
}
