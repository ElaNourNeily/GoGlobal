package com.skillforge.competitions.controllers;

import com.skillforge.competitions.dto.Dtos.*;
import com.skillforge.competitions.enums.*;
import com.skillforge.competitions.services.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/defis")
@RequiredArgsConstructor
public class DefiController {

    private final DefiService service;
    private final ParticipationService participationService;
    private final ClassementService classementService;

    @PostMapping
    public ResponseEntity<DefiResponse> creer(
            @Valid @RequestBody DefiRequest req) {

        DefiResponse result = service.creer(req);

        return ResponseEntity
                .created(URI.create(
                        "/api/v1/defis/" + result.id()
                ))
                .body(result);
    }

    @GetMapping
    public PageResponse<DefiResponse> rechercher(

            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long competitionId,
            @RequestParam(required = false) Difficulte difficulte,
            @RequestParam(required = false) EtatDefi statut,
            @RequestParam(required = false) Integer manche,
            @RequestParam(required = false) Integer pointsMin,
            @RequestParam(required = false) Integer pointsMax,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return service.rechercher(
                keyword, competitionId, difficulte, statut,
                manche, pointsMin, pointsMax,
                page, size, sortBy, direction
        );
    }

    @GetMapping("/{id}")
    public DefiResponse consulter(@PathVariable Long id) {

        return service.consulter(id);
    }

    @PatchMapping("/{id}")
    public DefiResponse modifier(
            @PathVariable Long id,
            @Valid @RequestBody DefiPatch req) {

        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {

        service.supprimer(id);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/publier")
    public DefiResponse publier(@PathVariable Long id) {

        return service.publier(id);
    }

    @PostMapping("/{id}/demarrer")
    public DefiResponse demarrer(@PathVariable Long id) {

        return service.demarrer(id);
    }

    @PostMapping("/{id}/terminer")
    public DefiResponse terminer(@PathVariable Long id) {

        return service.terminer(id);
    }

    @GetMapping("/{id}/participations")
    public PageResponse<ParticipationResponse> participations(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        service.consulter(id);

        return participationService.rechercher(
                null, null, id, null,
                null, null,
                page, size, "id", "asc"
        );
    }

    @GetMapping("/{id}/classement")
    public List<ClassementResponse> classement(
            @PathVariable Long id) {

        return classementService.classementDefi(id);
    }
}