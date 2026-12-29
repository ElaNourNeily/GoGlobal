package tn.esprit.skillforge.catalogue.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.skillforge.catalogue.dto.RessourceCreateRequest;
import tn.esprit.skillforge.catalogue.dto.RessourceRemplacementRequest;
import tn.esprit.skillforge.catalogue.dto.RessourceResponse;
import tn.esprit.skillforge.catalogue.dto.RessourceUpdateRequest;
import tn.esprit.skillforge.catalogue.service.RessourceService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ressources")
@Tag(name = "Ressources")
public class RessourceController {

    private static final String ECRITURE = "hasAnyRole('TEACHER','ADMIN')";

    private final RessourceService service;

    public RessourceController(RessourceService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Ajouter une ressource à un module")
    public ResponseEntity<RessourceResponse> creer(@Valid @RequestBody RessourceCreateRequest request) {
        RessourceResponse created = service.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les ressources d'un module (paramètre moduleId obligatoire)")
    public List<RessourceResponse> lister(@RequestParam UUID moduleId) {
        return service.lister(moduleId, CurrentUser.voitLesBrouillons());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une ressource")
    public RessourceResponse consulter(@PathVariable UUID id) {
        return service.consulter(id, CurrentUser.voitLesBrouillons());
    }

    @PatchMapping("/{id}")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Modifier une ressource")
    public RessourceResponse modifier(@PathVariable UUID id, @Valid @RequestBody RessourceUpdateRequest request) {
        return service.modifier(id, request);
    }

    @PostMapping("/{id}/remplacement")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Remplacer le contenu d'une ressource (nouvelle URL) : nouvelle version si la formation est publiée")
    public RessourceResponse remplacer(@PathVariable UUID id, @Valid @RequestBody RessourceRemplacementRequest request) {
        return service.remplacer(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Supprimer une ressource (409 si c'est la dernière d'un module publié)")
    public void supprimer(@PathVariable UUID id) {
        service.supprimer(id);
    }
}
