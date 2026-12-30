package tn.esprit.ateliers.web;

import static tn.esprit.ateliers.dto.AtelierDtos.*;
import static tn.esprit.ateliers.dto.PlanificationDtos.*;
import tn.esprit.ateliers.atelier.AtelierService;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
class PlanificationController {
    private final AtelierService service;

    PlanificationController(AtelierService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/salles")
    Page<SalleView> salles(@ParameterObject Pageable page) {
        return service.salles(PageSort.validate(page, "id", "nom", "capacite"));
    }

    @GetMapping("/api/v1/salles/{id}")
    SalleView salle(@PathVariable UUID id) { return service.salle(id); }

    @PostMapping("/api/v1/salles")
    ResponseEntity<SalleView> createSalle(@Valid @RequestBody SalleInput input) {
        SalleView salle = service.enregistrerSalle(null, input);
        return ResponseEntity.created(URI.create("/api/v1/salles/" + salle.id())).body(salle);
    }

    @PutMapping("/api/v1/salles/{id}")
    SalleView updateSalle(@PathVariable UUID id, @Valid @RequestBody SalleInput input) {
        return service.enregistrerSalle(id, input);
    }

    @DeleteMapping("/api/v1/salles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSalle(@PathVariable UUID id) { service.deleteSalle(id); }

    @GetMapping("/api/v1/creneaux/{id}")
    CreneauView creneau(@PathVariable UUID id) { return service.creneau(id); }

    @GetMapping("/api/v1/ateliers/{id}/creneau")
    CreneauView creneauAtelier(@PathVariable UUID id) { return service.creneauAtelier(id); }

    @PostMapping("/api/v1/ateliers/{id}/planifier")
    CreneauView planifier(@PathVariable UUID id, @Valid @RequestBody Planification input) {
        return service.planifier(id, input, false);
    }

    @PostMapping("/api/v1/ateliers/{id}/replanifier")
    CreneauView replanifier(@PathVariable UUID id, @Valid @RequestBody Planification input) {
        return service.planifier(id, input, true);
    }

    @PutMapping("/api/v1/ateliers/{id}/presences")
    AtelierView validerPresences(@PathVariable UUID id, @Valid @RequestBody Presences input) {
        return service.enregistrerPresences(id, input);
    }
}
