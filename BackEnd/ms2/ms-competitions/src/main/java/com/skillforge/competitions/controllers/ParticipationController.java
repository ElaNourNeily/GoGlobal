package com.skillforge.competitions.controllers;

import com.skillforge.competitions.dto.Dtos.*;
import com.skillforge.competitions.enums.EtatParticipation;
import com.skillforge.competitions.services.ParticipationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/participations")
@RequiredArgsConstructor
public class ParticipationController {

    private final ParticipationService service;

    @PostMapping
    public ResponseEntity<ParticipationResponse> inscrire(
            @Valid @RequestBody ParticipationRequest req) {

        ParticipationResponse result = service.inscrire(req);

        return ResponseEntity
                .created(URI.create(
                        "/api/v1/participations/" + result.id()
                ))
                .body(result);
    }

    @GetMapping
    public PageResponse<ParticipationResponse> rechercher(

            @RequestParam(required = false) String userId,
            @RequestParam(required = false) Long competitionId,
            @RequestParam(required = false) Long defiId,
            @RequestParam(required = false) EtatParticipation statut,
            @RequestParam(required = false) BigDecimal scoreMin,
            @RequestParam(required = false) BigDecimal scoreMax,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return service.rechercher(
                userId, competitionId, defiId, statut,
                scoreMin, scoreMax,
                page, size, sortBy, direction
        );
    }

    @GetMapping("/{id}")
    public ParticipationResponse consulter(@PathVariable Long id) {

        return service.consulter(id);
    }

    @PostMapping("/{id}/demarrer")
    public ParticipationResponse demarrer(@PathVariable Long id) {

        return service.demarrer(id);
    }

    @PostMapping("/{id}/soumettre")
    public ParticipationResponse soumettre(@PathVariable Long id) {

        return service.soumettre(id);
    }

    @PostMapping("/{id}/valider-score")
    public ParticipationResponse validerScore(
            @PathVariable Long id,
            @Valid @RequestBody ValidationScoreRequest req) {

        return service.validerScore(id, req);
    }

    @PostMapping("/{id}/annuler")
    public ParticipationResponse annuler(@PathVariable Long id) {

        return service.annuler(id);
    }

    @GetMapping("/etudiant/{userId}")
    public PageResponse<ParticipationResponse> participationsEtudiant(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return service.rechercher(
                userId, null, null, null,
                null, null,
                page, size, "id", "desc"
        );
    }
}