package tn.esprit.skillforge.catalogue.versioning;

import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.ModuleSnapshot;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.PrerequisSnapshot;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.RessourceSnapshot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Analyse d'impact (algorithme avancé n°2 du MS1) : compare deux instantanés d'une formation et décrit,
 * en français, ce qui a changé. Classe pure Java.
 */
public final class SnapshotDiff {

    /** Niveau d'impact d'un changement sur l'écosystème (autres formations, ateliers, certificats...). */
    public enum NiveauImpact { FAIBLE, MOYEN, ELEVE }

    /** Résultat de la comparaison. {@code structurel} = au moins un module/une ressource/un prérequis a disparu. */
    public record Result(List<String> changements, boolean structurel) {
        public boolean aucunChangement() {
            return changements.isEmpty();
        }
    }

    private SnapshotDiff() { }

    public static Result compare(FormationSnapshot ancien, FormationSnapshot actuel) {
        List<String> changes = new ArrayList<>();
        boolean[] structurel = {false};

        champ(changes, "Titre", ancien.titre(), actuel.titre());
        champ(changes, "Description", ancien.description(), actuel.description());
        champ(changes, "Niveau", ancien.niveau(), actuel.niveau());
        champ(changes, "Catégorie", ancien.categorie(), actuel.categorie());
        champ(changes, "Durée estimée (h)", ancien.dureeEstimeeHeures(), actuel.dureeEstimeeHeures());

        Map<UUID, ModuleSnapshot> avant = indexModules(ancien);
        Map<UUID, ModuleSnapshot> apres = indexModules(actuel);

        for (ModuleSnapshot m : apres.values()) {
            ModuleSnapshot old = avant.get(m.id());
            if (old == null) {
                changes.add("Module ajouté : « " + m.titre() + " »");
                continue;
            }
            if (!Objects.equals(old.titre(), m.titre())) {
                changes.add("Module renommé : « " + old.titre() + " » → « " + m.titre() + " »");
            }
            if (old.ordre() != m.ordre()) {
                changes.add("Module « " + m.titre() + " » déplacé : position " + old.ordre() + " → " + m.ordre());
            }
            if (!Objects.equals(old.description(), m.description())) {
                changes.add("Description du module « " + m.titre() + " » modifiée");
            }
            compareRessources(changes, structurel, m.titre(), old, m);
        }
        for (ModuleSnapshot m : avant.values()) {
            if (!apres.containsKey(m.id())) {
                changes.add("Module supprimé : « " + m.titre() + " »");
                structurel[0] = true;
            }
        }

        comparePrerequis(changes, structurel, ancien, actuel);
        return new Result(List.copyOf(changes), structurel[0]);
    }

    /**
     * Règle d'impact : plus il y a de formations PUBLIEES qui dépendent (même indirectement) de celle-ci, et plus
     * le changement est structurel, plus le niveau est élevé.
     */
    public static NiveauImpact niveau(int dependantsPublies, boolean structurel) {
        if ((structurel && dependantsPublies > 0) || dependantsPublies >= 3) {
            return NiveauImpact.ELEVE;
        }
        if (dependantsPublies >= 1 || structurel) {
            return NiveauImpact.MOYEN;
        }
        return NiveauImpact.FAIBLE;
    }

    // ------------------------------------------------------------------ interne

    private static void compareRessources(List<String> changes, boolean[] structurel, String moduleTitre,
                                          ModuleSnapshot old, ModuleSnapshot now) {
        Map<UUID, RessourceSnapshot> avant = old.ressources().stream()
                .collect(Collectors.toMap(RessourceSnapshot::id, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        Map<UUID, RessourceSnapshot> apres = now.ressources().stream()
                .collect(Collectors.toMap(RessourceSnapshot::id, Function.identity(), (a, b) -> a, LinkedHashMap::new));

        for (RessourceSnapshot r : apres.values()) {
            RessourceSnapshot o = avant.get(r.id());
            if (o == null) {
                changes.add("Ressource ajoutée dans « " + moduleTitre + " » : « " + r.titre() + " » (" + r.type() + ")");
            } else if (!Objects.equals(o.url(), r.url()) || o.type() != r.type() || !Objects.equals(o.titre(), r.titre())) {
                changes.add("Ressource modifiée dans « " + moduleTitre + " » : « " + o.titre() + " »"
                        + (Objects.equals(o.titre(), r.titre()) ? "" : " → « " + r.titre() + " »")
                        + (o.type() == r.type() ? "" : " (type " + o.type() + " → " + r.type() + ")")
                        + (Objects.equals(o.url(), r.url()) ? "" : " (nouvelle URL)"));
            }
        }
        for (RessourceSnapshot r : avant.values()) {
            if (!apres.containsKey(r.id())) {
                changes.add("Ressource supprimée dans « " + moduleTitre + " » : « " + r.titre() + " »");
                structurel[0] = true;
            }
        }
    }

    private static void comparePrerequis(List<String> changes, boolean[] structurel,
                                         FormationSnapshot ancien, FormationSnapshot actuel) {
        Map<UUID, PrerequisSnapshot> avant = ancien.prerequis().stream()
                .collect(Collectors.toMap(PrerequisSnapshot::requisId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        Map<UUID, PrerequisSnapshot> apres = actuel.prerequis().stream()
                .collect(Collectors.toMap(PrerequisSnapshot::requisId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        for (PrerequisSnapshot p : apres.values()) {
            PrerequisSnapshot o = avant.get(p.requisId());
            if (o == null) {
                changes.add("Prérequis ajouté : « " + p.requisTitre() + " »" + (p.obligatoire() ? " (obligatoire)" : " (recommandé)"));
            } else if (o.obligatoire() != p.obligatoire()) {
                changes.add("Prérequis « " + p.requisTitre() + " » : " + (o.obligatoire() ? "obligatoire" : "recommandé")
                        + " → " + (p.obligatoire() ? "obligatoire" : "recommandé"));
            }
        }
        for (PrerequisSnapshot p : avant.values()) {
            if (!apres.containsKey(p.requisId())) {
                changes.add("Prérequis retiré : « " + p.requisTitre() + " »");
                structurel[0] = true;
            }
        }
    }

    private static Map<UUID, ModuleSnapshot> indexModules(FormationSnapshot s) {
        return s.modules().stream()
                .collect(Collectors.toMap(ModuleSnapshot::id, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private static void champ(List<String> changes, String libelle, Object avant, Object apres) {
        if (!Objects.equals(avant, apres)) {
            changes.add(libelle + " modifié : « " + (avant == null ? "∅" : avant) + " » → « " + (apres == null ? "∅" : apres) + " »");
        }
    }
}
