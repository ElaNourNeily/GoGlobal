package tn.esprit.ateliers.web;

import static tn.esprit.ateliers.dto.AtelierDtos.*;
import tn.esprit.ateliers.atelier.AtelierService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class AtelierController {
    private final AtelierService service;
    public AtelierController(AtelierService service) { this.service=service; }
    @GetMapping("/api/v1/ateliers")
    public Page<AtelierView> list(@ParameterObject Pageable page) {
        return service.list(PageSort.validate(page, "id", "titre", "formationRef", "responsableId", "salle", "debut", "fin", "capacite", "version", "presencesValideesLe"));
    }
    @GetMapping("/api/v1/ateliers/{id}")
    public AtelierView get(@PathVariable UUID id) { return service.atelier(id); }
    @PostMapping("/api/v1/ateliers")
    public ResponseEntity<AtelierView> create(@Valid @RequestBody AtelierInput input) {
        AtelierView atelier = service.createAtelier(input);
        return ResponseEntity.created(URI.create("/api/v1/ateliers/" + atelier.id())).body(atelier);
    }
    @PatchMapping("/api/v1/ateliers/{id}")
    public AtelierView update(@PathVariable UUID id,@Valid @RequestBody AtelierPatch patch) { return service.updateAtelier(id, patch); }
    @DeleteMapping("/api/v1/ateliers/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) { service.delete(id); }
    @GetMapping("/internal/v1/ateliers/{id}/statut")
    AtelierStatus status(@PathVariable UUID id) { return service.status(id); }
}
