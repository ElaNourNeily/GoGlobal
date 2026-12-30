package com.skillforge.evaluations.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Question d'évaluation (QCM - Questionnaire à Choix Multiples).
 * 
 * SIMPLIFICATION (conforme à la présentation) :
 * - Plus de colonnes choixA, choixB, choixC, choixD séparées
 * - Plus de table question_options avec @ElementCollection
 * - Les options sont stockées dans UNE colonne JSON "options"
 * - Format : {"A": "Un langage", "B": "Un framework", "C": "Une BDD"}
 * - L'ordre est préservé grâce à LinkedHashMap
 * - bonneReponse peut être "A", "B", "C", "D" ou un texte jusqu'à 500 caractères
 */
@Entity
@Table(name = "question")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false, foreignKey = @ForeignKey(name = "fk_question_evaluation"))
    private Evaluation evaluation;

    @Column(nullable = false, length = 2000)
    private String enonce;

    /**
     * La bonne réponse : peut être "A", "B", "C", "D" ou un texte libre (jusqu'à 500 caractères).
     * Cette valeur NE DOIT JAMAIS être exposée à l'étudiant via l'API publique.
     */
    @Column(name = "bonne_reponse", nullable = false, length = 500)
    private String bonneReponse;

    /**
     * Options de la question stockées en JSON (as simple String).
     * Format : {"A": "Un langage", "B": "Un framework", "C": "Une base de données"}
     * TEMPORARY: Using String instead of Map to debug the issue
     */
    @Column(name = "options", columnDefinition = "TEXT", nullable = false, length = 5000)
    private String options;

    /**
     * Ordre d'affichage de la question dans le questionnaire (1, 2, 3...).
     */
    @Column(nullable = false)
    private Integer ordre;

    @Column(nullable = false)
    private Double points = 1.0;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public Question() {
    }

    // Getters et setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Evaluation getEvaluation() {
        return evaluation;
    }

    public void setEvaluation(Evaluation evaluation) {
        this.evaluation = evaluation;
    }

    public String getEnonce() {
        return enonce;
    }

    public void setEnonce(String enonce) {
        this.enonce = enonce;
    }

    public String getBonneReponse() {
        return bonneReponse;
    }

    public void setBonneReponse(String bonneReponse) {
        this.bonneReponse = bonneReponse;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }

    public Integer getOrdre() {
        return ordre;
    }

    public void setOrdre(Integer ordre) {
        this.ordre = ordre;
    }

    public Double getPoints() {
        return points;
    }

    public void setPoints(Double points) {
        this.points = points;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
