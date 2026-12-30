package tn.esprit.skillforge.catalogue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.skillforge.catalogue.domain.EtatFormation;
import tn.esprit.skillforge.catalogue.domain.Formation;
import tn.esprit.skillforge.catalogue.domain.Module;
import tn.esprit.skillforge.catalogue.domain.Ressource;
import tn.esprit.skillforge.catalogue.dto.RessourceCreateRequest;
import tn.esprit.skillforge.catalogue.dto.RessourceRemplacementRequest;
import tn.esprit.skillforge.catalogue.dto.RessourceResponse;
import tn.esprit.skillforge.catalogue.dto.RessourceUpdateRequest;
import tn.esprit.skillforge.catalogue.exception.ConflictException;
import tn.esprit.skillforge.catalogue.exception.ResourceNotFoundException;
import tn.esprit.skillforge.catalogue.repository.ModuleRepository;
import tn.esprit.skillforge.catalogue.repository.RessourceRepository;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class RessourceService {

    private final RessourceRepository ressources;
    private final ModuleRepository modules;
    private final VersioningService versioning;

    public RessourceService(RessourceRepository ressources, ModuleRepository modules, VersioningService versioning) {
        this.ressources = ressources;
        this.modules = modules;
        this.versioning = versioning;
    }

    public RessourceResponse creer(RessourceCreateRequest r) {
        Module m = modules.findById(r.moduleId()).orElseThrow(() -> ResourceNotFoundException.of("Module", r.moduleId()));
        Formation f = m.getFormation();
        f.assertModifiable();
        Ressource res = new Ressource(r.type(), r.titre().trim(), r.url().trim(), r.dureeMinutes());
        m.ajouterRessource(res);
        ressources.saveAndFlush(res);
        versioning.apresModification(f, "Ressource ajoutée : « " + res.getTitre() + " »");
        return RessourceResponse.from(res);
    }

    @Transactional(readOnly = true)
    public List<RessourceResponse> lister(UUID moduleId, boolean voitLesBrouillons) {
        Module m = modules.findById(moduleId).orElseThrow(() -> ResourceNotFoundException.of("Module", moduleId));
        if (!voitLesBrouillons && m.getFormation().getStatut() != EtatFormation.PUBLIEE) {
            throw ResourceNotFoundException.of("Module", moduleId);
        }
        return m.getRessources().stream().map(RessourceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RessourceResponse consulter(UUID id, boolean voitLesBrouillons) {
        Ressource r = charger(id);
        if (!voitLesBrouillons && r.getModule().getFormation().getStatut() != EtatFormation.PUBLIEE) {
            throw ResourceNotFoundException.of("Ressource", id);
        }
        return RessourceResponse.from(r);
    }

    public RessourceResponse modifier(UUID id, RessourceUpdateRequest u) {
        Ressource r = charger(id);
        Formation f = r.getModule().getFormation();
        f.assertModifiable();
        if (u.type() != null) {
            r.setType(u.type());
        }
        if (u.titre() != null) {
            r.setTitre(u.titre().trim());
        }
        if (u.url() != null) {
            r.setUrl(u.url().trim());
        }
        if (u.dureeMinutes() != null) {
            r.setDureeMinutes(u.dureeMinutes());
        }
        versioning.apresModification(f, "Ressource modifiée : « " + r.getTitre() + " »");
        return RessourceResponse.from(r);
    }

    /** Remplace le contenu de la ressource (nouvelle URL, éventuellement nouveau type/titre) : nouvelle version de contenu. */
    public RessourceResponse remplacer(UUID id, RessourceRemplacementRequest req) {
        Ressource r = charger(id);
        Formation f = r.getModule().getFormation();
        f.assertModifiable();
        r.remplacer(req.type(), req.titre() == null ? null : req.titre().trim(), req.url().trim());
        versioning.apresModification(f, "Ressource remplacée : « " + r.getTitre() + " »");
        return RessourceResponse.from(r);
    }

    public void supprimer(UUID id) {
        Ressource r = charger(id);
        Module m = r.getModule();
        Formation f = m.getFormation();
        f.assertModifiable();
        if (f.getStatut() == EtatFormation.PUBLIEE && m.getRessources().size() <= 1) {
            throw new ConflictException("Le module « " + m.getTitre() + " » d'une formation publiée doit conserver au moins une ressource.");
        }
        String titre = r.getTitre();
        m.retirerRessource(r);
        versioning.apresModification(f, "Ressource supprimée : « " + titre + " »");
    }

    private Ressource charger(UUID id) {
        return ressources.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Ressource", id));
    }
}
