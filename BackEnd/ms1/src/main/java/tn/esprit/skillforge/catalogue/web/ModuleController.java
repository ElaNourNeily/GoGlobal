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
import tn.esprit.skillforge.catalogue.dto.ModuleCreateRequest;
import tn.esprit.skillforge.catalogue.dto.ModuleResponse;
import tn.esprit.skillforge.catalogue.dto.ModuleUpdateRequest;
import tn.esprit.skillforge.catalogue.service.ModuleService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/modules")
@Tag(name = "Modules")
public class ModuleController {

    private static final String ECRITURE = "hasAnyRole('TEACHER','ADMIN')";

    private final ModuleService service;

    public ModuleController(ModuleService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Créer un module (ordre optionnel : insertion à la position demandée)")
    public ResponseEntity<ModuleResponse> creer(@Valid @RequestBody ModuleCreateRequest request) {
        ModuleResponse created = service.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les modules (filtre optionnel formationId)")
    public List<ModuleResponse> lister(@RequestParam(required = false) UUID formationId) {
        return service.lister(formationId, CurrentUser.voitLesBrouillons());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un module avec ses ressources")
    public ModuleResponse consulter(@PathVariable UUID id) {
        return service.consulter(id, CurrentUser.voitLesBrouillons());
    }

    @PatchMapping("/{id}")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Modifier un module (titre, description, position)")
    public ModuleResponse modifier(@PathVariable UUID id, @Valid @RequestBody ModuleUpdateRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Supprimer un module (409 si c'est le dernier module d'une formation publiée)")
    public void supprimer(@PathVariable UUID id) {
        service.supprimer(id);
    }
}
