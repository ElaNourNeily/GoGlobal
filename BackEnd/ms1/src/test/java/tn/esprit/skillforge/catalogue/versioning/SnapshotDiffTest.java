package tn.esprit.skillforge.catalogue.versioning;

import org.junit.jupiter.api.Test;
import tn.esprit.skillforge.catalogue.domain.TypeRessource;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.ModuleSnapshot;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.PrerequisSnapshot;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.RessourceSnapshot;
import tn.esprit.skillforge.catalogue.versioning.SnapshotDiff.NiveauImpact;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SnapshotDiffTest {

    private final UUID m1 = UUID.randomUUID();
    private final UUID m2 = UUID.randomUUID();
    private final UUID r1 = UUID.randomUUID();
    private final UUID req = UUID.randomUUID();

    private FormationSnapshot base() {
        return new FormationSnapshot("Java", "desc", "DEBUTANT", "Java", 10,
                List.of(new ModuleSnapshot(m1, "Intro", null, 1,
                                List.of(new RessourceSnapshot(r1, TypeRessource.PDF, "Support", "https://x/a.pdf"))),
                        new ModuleSnapshot(m2, "Collections", null, 2, List.of())),
                List.of());
    }

    @Test
    void aucunChangement() {
        SnapshotDiff.Result r = SnapshotDiff.compare(base(), base());
        assertThat(r.aucunChangement()).isTrue();
        assertThat(r.structurel()).isFalse();
    }

    @Test
    void changementsNonStructurels() {
        FormationSnapshot apres = new FormationSnapshot("Java SE", "desc", "DEBUTANT", "Java", 10,
                List.of(new ModuleSnapshot(m1, "Intro", null, 1,
                                List.of(new RessourceSnapshot(r1, TypeRessource.PDF, "Support", "https://x/b.pdf"))),
                        new ModuleSnapshot(m2, "Collections", null, 2, List.of()),
                        new ModuleSnapshot(UUID.randomUUID(), "Streams", null, 3, List.of())),
                List.of());
        SnapshotDiff.Result r = SnapshotDiff.compare(base(), apres);
        assertThat(r.structurel()).isFalse();
        assertThat(r.changements()).anyMatch(s -> s.contains("Titre modifié"));
        assertThat(r.changements()).anyMatch(s -> s.contains("Module ajouté") && s.contains("Streams"));
        assertThat(r.changements()).anyMatch(s -> s.contains("nouvelle URL"));
    }

    @Test
    void suppressionsEtPrerequisSontStructurels() {
        FormationSnapshot apres = new FormationSnapshot("Java", "desc", "DEBUTANT", "Java", 10,
                List.of(new ModuleSnapshot(m1, "Intro", null, 1, List.of())),
                List.of(new PrerequisSnapshot(req, "Bases", true)));
        SnapshotDiff.Result r = SnapshotDiff.compare(base(), apres);
        assertThat(r.structurel()).isTrue();
        assertThat(r.changements()).anyMatch(s -> s.contains("Module supprimé") && s.contains("Collections"));
        assertThat(r.changements()).anyMatch(s -> s.contains("Ressource supprimée"));
        assertThat(r.changements()).anyMatch(s -> s.contains("Prérequis ajouté") && s.contains("obligatoire"));
    }

    @Test
    void deplacementDeModule() {
        FormationSnapshot apres = new FormationSnapshot("Java", "desc", "DEBUTANT", "Java", 10,
                List.of(new ModuleSnapshot(m2, "Collections", null, 1, List.of()),
                        new ModuleSnapshot(m1, "Intro", null, 2,
                                List.of(new RessourceSnapshot(r1, TypeRessource.PDF, "Support", "https://x/a.pdf")))),
                List.of());
        SnapshotDiff.Result r = SnapshotDiff.compare(base(), apres);
        assertThat(r.changements()).anyMatch(s -> s.contains("déplacé") && s.contains("1 → 2"));
        assertThat(r.structurel()).isFalse();
    }

    @Test
    void niveauDImpact() {
        assertThat(SnapshotDiff.niveau(0, false)).isEqualTo(NiveauImpact.FAIBLE);
        assertThat(SnapshotDiff.niveau(0, true)).isEqualTo(NiveauImpact.MOYEN);
        assertThat(SnapshotDiff.niveau(1, false)).isEqualTo(NiveauImpact.MOYEN);
        assertThat(SnapshotDiff.niveau(1, true)).isEqualTo(NiveauImpact.ELEVE);
        assertThat(SnapshotDiff.niveau(3, false)).isEqualTo(NiveauImpact.ELEVE);
    }
}
