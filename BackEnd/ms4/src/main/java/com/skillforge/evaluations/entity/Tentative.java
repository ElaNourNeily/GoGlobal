package com.skillforge.evaluations.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tentative d'évaluation par un étudiant (table TECHNIQUE, PAS de CRUD).
 * 
 * SIMPLIFICATION :
 * - Plus de table tentative_reponses (relation @ElementCollection supprimée)
 * - 2 colonnes JSON : questions_ids (liste des questions tirées) et reponses (map questionId -> réponse)
 * - userId extrait automatiquement du JWT (claim 'sub') quand la sécurité est activée
 * 
 * Cette table est créée/mise à jour UNIQUEMENT par :
 * - POST /evaluations/{id}/generer → crée tentative avec questions_ids
 * - POST /tentatives/{id}/corriger → met à jour score, statut, dateFin
 */
@Entity
@Table(name = "tentative")
public class Tentative {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID evaluationId;

    /**
     * Référence externe vers l'utilisateur Keycloak (UUID, extrait du JWT claim 'sub').
     * Pas de relation JPA avec une base externe.
     */
    @Column(nullable = false)
    private UUID userId;

    /**
     * Liste ordonnée des IDs des questions tirées par genererQuestionnaire().
     * Format JSON : ["uuid1", "uuid2", "uuid3"]
     * L'ordre est préservé via List (et non Set).
     */
    @Column(name = "questions_ids", columnDefinition = "TEXT")
    @Convert(converter = JsonListConverter.class)
    private List<String> questionsIds = new ArrayList<>();

    /**
     * Réponses de l'étudiant : map questionId -> réponse donnée.
     * Format JSON : {"uuid1": "A", "uuid2": "B", "uuid3": "Un texte libre"}
     * Stockée en JSON dans une seule colonne (plus de table séparée).
     */
    @Column(name = "reponses", columnDefinition = "TEXT")
    @Convert(converter = JsonMapConverter.class)
    private Map<String, String> reponses = new HashMap<>();

    @Column(nullable = false)
    private Double score = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TentativeStatut statut = TentativeStatut.EN_COURS;

    @Column(nullable = false)
    private LocalDateTime dateDebut;

    private LocalDateTime dateFin;

    public Tentative() {
    }

    // Getters et setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getEvaluationId() {
        return evaluationId;
    }

    public void setEvaluationId(UUID evaluationId) {
        this.evaluationId = evaluationId;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public List<String> getQuestionsIds() {
        return questionsIds;
    }

    public void setQuestionsIds(List<String> questionsIds) {
        this.questionsIds = questionsIds;
    }

    public Map<String, String> getReponses() {
        return reponses;
    }

    public void setReponses(Map<String, String> reponses) {
        this.reponses = reponses;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public TentativeStatut getStatut() {
        return statut;
    }

    public void setStatut(TentativeStatut statut) {
        this.statut = statut;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDateTime dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDateTime dateFin) {
        this.dateFin = dateFin;
    }
}
