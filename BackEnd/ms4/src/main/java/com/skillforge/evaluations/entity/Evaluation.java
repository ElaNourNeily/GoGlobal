package com.skillforge.evaluations.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Évaluation pédagogique : examen ou test associé à une formation.
 * Les questions sont gérées dans une relation OneToMany.
 * formationRef est un UUID externe (pas de clé étrangère vers MS1).
 */
@Entity
@Table(name = "evaluation")
public class Evaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(length = 2000)
    private String description;

    /**
     * Référence externe vers une formation du MS1-Catalogue (UUID).
     * Pas de relation JPA entre les bases de différents microservices.
     */
    @Column(nullable = false)
    private UUID formationRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EvaluationStatut statut = EvaluationStatut.BROUILLON;

    @Column(nullable = false)
    private Integer dureeMinutes = 60;

    @Column(nullable = false)
    private Double scoreMinimum = 50.0;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "evaluation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Question> questions = new ArrayList<>();

    public Evaluation() {
    }

    // Getters et setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public UUID getFormationRef() {
        return formationRef;
    }

    public void setFormationRef(UUID formationRef) {
        this.formationRef = formationRef;
    }

    public EvaluationStatut getStatut() {
        return statut;
    }

    public void setStatut(EvaluationStatut statut) {
        this.statut = statut;
    }

    public Integer getDureeMinutes() {
        return dureeMinutes;
    }

    public void setDureeMinutes(Integer dureeMinutes) {
        this.dureeMinutes = dureeMinutes;
    }

    public Double getScoreMinimum() {
        return scoreMinimum;
    }

    public void setScoreMinimum(Double scoreMinimum) {
        this.scoreMinimum = scoreMinimum;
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

    public List<Question> getQuestions() {
        return questions;
    }

    public void setQuestions(List<Question> questions) {
        this.questions = questions;
    }
}
