package tn.esprit.skillforge.catalogue.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.skillforge.catalogue.dto.CyclesResponse;
import tn.esprit.skillforge.catalogue.dto.PrerequisCreateRequest;
import tn.esprit.skillforge.catalogue.dto.PrerequisResponse;
import tn.esprit.skillforge.catalogue.service.PrerequisService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/prerequis")
@Tag(name = "Prérequis", description = "Graphe orienté acyclique des prérequis entre formations")
public class PrerequisController {

    private static final String ECRITURE = "hasAnyRole('TEACHER','ADMIN')";

    private final PrerequisService service;

    public PrerequisController(PrerequisService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Ajouter un prérequis (409 si un cycle serait créé)")
    public ResponseEntity<PrerequisResponse> creer(@Valid @RequestBody PrerequisCreateRequest request) {
        PrerequisResponse created = service.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Lister les prérequis (filtre optionnel formationId)")
    public List<PrerequisResponse> lister(@RequestParam(required = false) UUID formationId) {
        return service.lister(formationId);
    }

    @GetMapping("/{id}")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Consulter un prérequis")
    public PrerequisResponse consulter(@PathVariable UUID id) {
        return service.consulter(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Supprimer un prérequis")
    public void supprimer(@PathVariable UUID id) {
        service.supprimer(id);
    }

    @GetMapping("/verification")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Contrôle d'intégrité : le graphe des prérequis est-il acyclique ?")
    public CyclesResponse verification() {
        return service.verifierGraphe();
    }
}
