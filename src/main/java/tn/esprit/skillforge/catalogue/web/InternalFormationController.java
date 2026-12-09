package tn.esprit.skillforge.catalogue.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.skillforge.catalogue.dto.StatutFormationResponse;
import tn.esprit.skillforge.catalogue.service.FormationService;

import java.util.UUID;

/**
 * Contrat INTERNE (service-à-service) : jamais routé par l'API Gateway vers l'extérieur.
 * Consommé par MS3 Ateliers (OpenFeign) et MS6 Feedbacks (client REST Python) avec un jeton JWT de service
 * (grant Client Credentials) : toute identité authentifiée est acceptée, aucun rôle utilisateur n'est exigé.
 */
@RestController
@RequestMapping("/internal/v1/formations")
@Tag(name = "Interne (service-à-service)")
public class InternalFormationController {

    private final FormationService service;

    public InternalFormationController(FormationService service) {
        this.service = service;
    }

    @GetMapping("/{id}/statut")
    @Operation(summary = "Statut d'une formation (MS3 vérifie la formation avant de créer un atelier ; MS6 avant un feedback)",
            description = "200 avec publiee=true/false ; 404 si la formation n'existe pas.")
    public StatutFormationResponse statut(@PathVariable UUID id) {
        return service.statut(id);
    }
}
