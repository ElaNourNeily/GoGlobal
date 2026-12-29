package tn.esprit.skillforge.catalogue.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.skillforge.catalogue.domain.EtatFormation;
import tn.esprit.skillforge.catalogue.domain.NiveauFormation;
import tn.esprit.skillforge.catalogue.dto.FormationCreateRequest;
import tn.esprit.skillforge.catalogue.dto.FormationResponse;
import tn.esprit.skillforge.catalogue.dto.FormationUpdateRequest;
import tn.esprit.skillforge.catalogue.dto.ImpactResponse;
import tn.esprit.skillforge.catalogue.dto.ModuleResponse;
import tn.esprit.skillforge.catalogue.dto.PageResponse;
import tn.esprit.skillforge.catalogue.dto.ParcoursResponse;
import tn.esprit.skillforge.catalogue.dto.PrerequisResponse;
import tn.esprit.skillforge.catalogue.dto.ReorderModulesRequest;
import tn.esprit.skillforge.catalogue.dto.VersionResponse;
import tn.esprit.skillforge.catalogue.service.FormationService;
import tn.esprit.skillforge.catalogue.service.PrerequisService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/formations")
@Tag(name = "Formations", description = "CRUD des formations, publication, analyse d'impact et parcours recommandé")
public class FormationController {

    private static final String ECRITURE = "hasAnyRole('TEACHER','ADMIN')";

    private final FormationService service;
    private final PrerequisService prerequisService;

    public FormationController(FormationService service, PrerequisService prerequisService) {
        this.service = service;
        this.prerequisService = prerequisService;
    }

    @PostMapping
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Créer une formation (BROUILLON)")
    public ResponseEntity<FormationResponse> creer(@Valid @RequestBody FormationCreateRequest request) {
        FormationResponse created = service.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les formations (étudiants : catalogue publié uniquement)")
    public PageResponse<FormationResponse> lister(
            @RequestParam(required = false) EtatFormation statut,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String categorie,
            @RequestParam(required = false) NiveauFormation niveau,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.lister(statut, q, categorie, niveau, CurrentUser.voitLesBrouillons(), pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une formation avec ses modules et ressources")
    public FormationResponse consulter(@PathVariable UUID id) {
        return service.consulter(id, CurrentUser.voitLesBrouillons());
    }

    @PatchMapping("/{id}")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Modifier une formation (une formation publiée passe à la version suivante)")
    public FormationResponse modifier(@PathVariable UUID id, @Valid @RequestBody FormationUpdateRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Supprimer un brouillon (409 si la formation a été publiée : l'archiver)")
    public void supprimer(@PathVariable UUID id) {
        service.supprimer(id);
    }

    // ---- opérations avancées -------------------------------------------------------------------------------

    @PostMapping("/{id}/publication")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Publier (ou republier) une formation et émettre l'événement FormationPublished",
            description = "409 si : aucun module, module sans ressource, cycle de prérequis, prérequis obligatoire non publié, "
                    + "ou version déjà publiée.")
    public FormationResponse publier(@PathVariable UUID id) {
        return service.publier(id);
    }

    @PostMapping("/{id}/archivage")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Archiver une formation")
    public FormationResponse archiver(@PathVariable UUID id) {
        return service.archiver(id);
    }

    @GetMapping("/{id}/impact")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Analyse d'impact : formations dépendantes + changements depuis la dernière publication")
    public ImpactResponse impact(@PathVariable UUID id) {
        return service.impact(id);
    }

    @GetMapping("/{id}/versions")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Historique des versions de contenu")
    public List<VersionResponse> versions(@PathVariable UUID id) {
        return service.historique(id);
    }

    @GetMapping("/{id}/prerequis")
    @Operation(summary = "Prérequis directs d'une formation")
    public List<PrerequisResponse> prerequis(@PathVariable UUID id) {
        service.consulter(id, CurrentUser.voitLesBrouillons());
        return prerequisService.lister(id);
    }

    @GetMapping("/{id}/parcours")
    @Operation(summary = "Parcours recommandé : tous les prérequis (transitifs) dans l'ordre, puis la formation")
    public ParcoursResponse parcours(@PathVariable UUID id) {
        return service.parcours(id, CurrentUser.voitLesBrouillons());
    }

    @GetMapping("/{id}/modules")
    @Operation(summary = "Modules d'une formation, dans l'ordre")
    public List<ModuleResponse> modules(@PathVariable UUID id) {
        return service.modules(id, CurrentUser.voitLesBrouillons());
    }

    @PutMapping("/{id}/modules/ordre")
    @PreAuthorize(ECRITURE)
    @Operation(summary = "Réordonner les modules (liste complète des identifiants dans le nouvel ordre)")
    public List<ModuleResponse> reordonner(@PathVariable UUID id, @Valid @RequestBody ReorderModulesRequest request) {
        return service.reordonner(id, request);
    }
}
