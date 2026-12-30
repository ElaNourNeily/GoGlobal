package com.skillforge.evaluations.controller;

import com.skillforge.evaluations.dto.GenererQuestionnaireResponse;
import com.skillforge.evaluations.dto.TentativeRequest;
import com.skillforge.evaluations.dto.TentativeResponse;
import com.skillforge.evaluations.service.TentativeService;
import com.skillforge.evaluations.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Tentatives", description = "Gestion des tentatives d'évaluation")
public class TentativeController {

    private final TentativeService tentativeService;

    public TentativeController(TentativeService tentativeService) {
        this.tentativeService = tentativeService;
    }

    @PostMapping("/evaluations/{id}/generer")
    @Operation(summary = "Générer un questionnaire pour un étudiant", 
               description = "Crée une tentative EN_COURS et retourne les questions SANS les bonnes réponses")
    @ApiResponse(responseCode = "200", description = "Questionnaire généré")
    @ApiResponse(responseCode = "404", description = "Évaluation ou questions non trouvées",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public GenererQuestionnaireResponse genererQuestionnaire(
            @Parameter(description = "ID de l'évaluation") @PathVariable UUID id,
            @Parameter(description = "ID de l'utilisateur (Keycloak)") @RequestParam(required = false, defaultValue = "00000000-0000-0000-0000-000000000001") UUID userId,
            @RequestHeader(name = "X-User-Id", required = false) UUID authenticatedUserId) {
        return tentativeService.genererQuestionnaire(id, authenticatedUserId != null ? authenticatedUserId : userId);
    }

    @PostMapping("/tentatives/{id}/corriger")
    @Operation(summary = "Corriger les réponses d'une tentative", 
               description = "Calcule le score, passe au statut CORRIGEE, puis VALIDEE si score >= scoreMinimum")
    @ApiResponse(responseCode = "200", description = "Tentative corrigée")
    @ApiResponse(responseCode = "404", description = "Tentative non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TentativeResponse corriger(@Parameter(description = "ID de la tentative") @PathVariable UUID id,
            @RequestHeader(name = "X-User-Id", required = false) UUID authenticatedUserId) {
        requireOwner(id, authenticatedUserId);
        return tentativeService.corriger(id);
    }

    @GetMapping("/tentatives")
    @Operation(summary = "Lister les tentatives d'un utilisateur")
    @ApiResponse(responseCode = "200", description = "Liste des tentatives")
    public List<TentativeResponse> findByUser(
            @Parameter(description = "ID de l'utilisateur") @RequestParam(required = false, defaultValue = "00000000-0000-0000-0000-000000000001") UUID userId,
            @RequestHeader(name = "X-User-Id", required = false) UUID authenticatedUserId) {
        return tentativeService.findByUser(authenticatedUserId != null ? authenticatedUserId : userId);
    }

    @GetMapping("/tentatives/{id}")
    @Operation(summary = "Consulter une tentative")
    @ApiResponse(responseCode = "200", description = "Tentative trouvée")
    @ApiResponse(responseCode = "404", description = "Tentative non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TentativeResponse findById(@Parameter(description = "ID de la tentative") @PathVariable UUID id,
            @RequestHeader(name = "X-User-Id", required = false) UUID authenticatedUserId) {
        requireOwner(id, authenticatedUserId);
        return tentativeService.findById(id);
    }

    @PostMapping("/tentatives/{id}/soumettre")
    @Operation(summary = "Soumettre les réponses d'une tentative (sans correction automatique)")
    @ApiResponse(responseCode = "200", description = "Réponses soumises")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Tentative non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TentativeResponse soumettre(
            @Parameter(description = "ID de la tentative") @PathVariable UUID id,
            @Valid @RequestBody TentativeRequest request,
            @RequestHeader(name = "X-User-Id", required = false) UUID authenticatedUserId) {
        requireOwner(id, authenticatedUserId);
        return tentativeService.soumettre(id, request);
    }

    // The loopback gateway strips spoofed X-User-Id and replaces it with JWT sub.
    // Preserve direct local testing when no gateway identity is present.
    private void requireOwner(UUID tentativeId, UUID authenticatedUserId) {
        if (authenticatedUserId != null &&
                !authenticatedUserId.equals(tentativeService.findById(tentativeId).userId())) {
            throw new ResourceNotFoundException("Tentative", tentativeId);
        }
    }
}

