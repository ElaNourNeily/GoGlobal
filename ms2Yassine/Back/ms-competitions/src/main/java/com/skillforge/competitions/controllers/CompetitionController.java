package com.skillforge.competitions.controllers;

import com.skillforge.competitions.dto.Dtos.*;
import com.skillforge.competitions.enums.*;
import com.skillforge.competitions.services.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/competitions")
@RequiredArgsConstructor
public class CompetitionController {

    private final CompetitionService service;
    private final DefiService defiService;
    private final PlanificationService planificationService;
    private final ClassementService classementService;

    @PostMapping
    public ResponseEntity<CompetitionResponse> creer(
            @Valid @RequestBody CompetitionRequest req) {

        CompetitionResponse result = service.creer(req);

        return ResponseEntity
                .created(URI.create(
                        "/api/v1/competitions/" + result.id()
                ))
                .body(result);
    }

    @GetMapping
    public PageResponse<CompetitionResponse> rechercher(

            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) EtatCompetition statut,
            @RequestParam(required = false) FormatCompetition format,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dateDebut,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dateFin,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return service.rechercher(
                keyword, statut, format, dateDebut, dateFin,
                page, size, sortBy, direction
        );
    }

    @GetMapping("/{id}")
    public CompetitionResponse consulter(@PathVariable Long id) {

        return service.consulter(id);
    }

    @PatchMapping("/{id}")
    public CompetitionResponse modifier(
            @PathVariable Long id,
            @Valid @RequestBody CompetitionPatch req) {

        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {

        service.supprimer(id);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/ouvrir")
    public CompetitionResponse ouvrir(@PathVariable Long id) {

        return service.ouvrir(id);
    }

    @PostMapping("/{id}/demarrer")
    public CompetitionResponse demarrer(@PathVariable Long id) {

        return service.demarrer(id);
    }

    @PostMapping("/{id}/terminer")
    public CompetitionResponse terminer(@PathVariable Long id) {

        return service.terminer(id);
    }

    @PostMapping("/{id}/annuler")
    public CompetitionResponse annuler(@PathVariable Long id) {

        return service.annuler(id);
    }

    @GetMapping("/{id}/defis")
    public PageResponse<DefiResponse> defis(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        service.consulter(id);

        return defiService.rechercher(
                null, id, null, null,
                null, null, null,
                page, size, "id", "asc"
        );
    }

    @PostMapping("/{id}/generer-phases")
    public PlanificationResponse genererPhases(
            @PathVariable Long id,
            @Valid @RequestBody GenerationManchesRequest req) {

        return planificationService.generer(id, req);
    }

    @GetMapping("/{id}/manches")
    public PlanificationResponse manches(@PathVariable Long id) {

        return planificationService.consulter(id);
    }

    @GetMapping("/{id}/classement")
    public List<ClassementResponse> classement(
            @PathVariable Long id,
            @RequestParam(required = false) Integer manche,
            @RequestParam(required = false) Long defiId) {

        return classementService.classement(id, manche, defiId);
    }

    @GetMapping("/{id}/classement/top3")
    public List<ClassementResponse> top3(@PathVariable Long id) {

        return classementService.top3(id);
    }

    @GetMapping("/{id}/classement/etudiant/{userId}")
    public ClassementResponse rangEtudiant(
            @PathVariable Long id,
            @PathVariable String userId) {

        return classementService.rangEtudiant(id, userId);
    }
}