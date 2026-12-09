package tn.esprit.skillforge.catalogue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.skillforge.catalogue.domain.EtatFormation;
import tn.esprit.skillforge.catalogue.domain.Formation;
import tn.esprit.skillforge.catalogue.domain.Module;
import tn.esprit.skillforge.catalogue.dto.ModuleCreateRequest;
import tn.esprit.skillforge.catalogue.dto.ModuleResponse;
import tn.esprit.skillforge.catalogue.dto.ModuleUpdateRequest;
import tn.esprit.skillforge.catalogue.exception.ConflictException;
import tn.esprit.skillforge.catalogue.exception.ResourceNotFoundException;
import tn.esprit.skillforge.catalogue.repository.FormationRepository;
import tn.esprit.skillforge.catalogue.repository.ModuleRepository;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ModuleService {

    private final ModuleRepository modules;
    private final FormationRepository formations;
    private final VersioningService versioning;

    public ModuleService(ModuleRepository modules, FormationRepository formations, VersioningService versioning) {
        this.modules = modules;
        this.formations = formations;
        this.versioning = versioning;
    }

    public ModuleResponse creer(ModuleCreateRequest r) {
        Formation f = formations.findById(r.formationId())
                .orElseThrow(() -> ResourceNotFoundException.of("Formation", r.formationId()));
        f.assertModifiable();
        Module m = new Module(r.titre().trim(), r.description());
        f.ajouterModule(m, r.ordre());
        modules.save(m);
        versioning.apresModification(f, "Module ajouté : « " + m.getTitre() + " »");
        return ModuleResponse.from(m, true);
    }

    @Transactional(readOnly = true)
    public List<ModuleResponse> lister(UUID formationId, boolean voitLesBrouillons) {
        if (formationId == null) {
            return modules.findAll().stream()
                    .filter(m -> voitLesBrouillons || m.getFormation().getStatut() == EtatFormation.PUBLIEE)
                    .map(m -> ModuleResponse.from(m, false))
                    .toList();
        }
        Formation f = formations.findById(formationId)
                .orElseThrow(() -> ResourceNotFoundException.of("Formation", formationId));
        if (!voitLesBrouillons && f.getStatut() != EtatFormation.PUBLIEE) {
            throw ResourceNotFoundException.of("Formation", formationId);
        }
        return f.getModules().stream().map(m -> ModuleResponse.from(m, true)).toList();
    }

    @Transactional(readOnly = true)
    public ModuleResponse consulter(UUID id, boolean voitLesBrouillons) {
        Module m = charger(id);
        if (!voitLesBrouillons && m.getFormation().getStatut() != EtatFormation.PUBLIEE) {
            throw ResourceNotFoundException.of("Module", id);
        }
        return ModuleResponse.from(m, true);
    }

    public ModuleResponse modifier(UUID id, ModuleUpdateRequest r) {
        Module m = charger(id);
        Formation f = m.getFormation();
        f.assertModifiable();
        if (r.titre() != null) {
            m.setTitre(r.titre().trim());
        }
        if (r.description() != null) {
            m.setDescription(r.description());
        }
        if (r.ordre() != null && r.ordre() != m.getOrdre()) {
            f.deplacerModule(m, r.ordre());
        }
        versioning.apresModification(f, "Module modifié : « " + m.getTitre() + " »");
        return ModuleResponse.from(m, true);
    }

    /**
     * Suppression : autorisée tant que la formation n'est pas archivée. Une formation publiée doit conserver
     * au moins un module (sinon elle ne serait plus publiable) ; la version de contenu est incrémentée.
     */
    public void supprimer(UUID id) {
        Module m = charger(id);
        Formation f = m.getFormation();
        f.assertModifiable();
        if (f.getStatut() == EtatFormation.PUBLIEE && f.getModules().size() <= 1) {
            throw new ConflictException("Une formation publiée doit conserver au moins un module : archivez-la plutôt.");
        }
        String titre = m.getTitre();
        f.retirerModule(m);
        versioning.apresModification(f, "Module supprimé : « " + titre + " »");
    }

    private Module charger(UUID id) {
        return modules.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Module", id));
    }
}
