package tn.esprit.skillforge.catalogue.graph;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PrerequisiteGraphTest {

    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();
    private final UUID c = UUID.randomUUID();
    private final UUID d = UUID.randomUUID();

    /** C exige B ; D exige B ; B exige A. */
    private PrerequisiteGraph dag() {
        PrerequisiteGraph g = new PrerequisiteGraph();
        g.addEdge(c, b);
        g.addEdge(b, a);
        g.addEdge(d, b);
        return g;
    }

    @Test
    void unDagNaPasDeCycle() {
        assertThat(dag().findCycle()).isEmpty();
    }

    @Test
    void detecteLesArcsQuiCreeraientUnCycle() {
        PrerequisiteGraph g = dag();
        assertThat(g.wouldCreateCycle(a, c)).isTrue();   // A exigerait C qui exige B qui exige A
        assertThat(g.wouldCreateCycle(a, a)).isTrue();   // auto-référence
        assertThat(g.wouldCreateCycle(c, a)).isFalse();  // raccourci légitime
        assertThat(g.wouldCreateCycle(d, c)).isFalse();
    }

    @Test
    void trouveUnCycleDeBoutEnBout() {
        PrerequisiteGraph g = dag();
        g.addEdge(a, c);
        Optional<List<UUID>> cycle = g.findCycle();
        assertThat(cycle).isPresent();
        List<UUID> path = cycle.get();
        assertThat(path.get(0)).isEqualTo(path.get(path.size() - 1));
        assertThat(path).contains(a, b, c);
    }

    @Test
    void fermeturesTransitives() {
        PrerequisiteGraph g = dag();
        assertThat(g.allRequirements(c)).containsExactlyInAnyOrder(b, a);
        assertThat(g.allDependents(a)).containsExactlyInAnyOrder(b, c, d);
        assertThat(g.directDependents(b)).isEqualTo(Set.of(c, d));
        assertThat(g.allRequirements(a)).isEmpty();
    }

    @Test
    void parcoursRecommandePlaceLesPrerequisEnPremier() {
        assertThat(dag().learningPath(c)).containsExactly(a, b, c);
        assertThat(dag().learningPath(a)).containsExactly(a);
    }

    @Test
    void parcoursImpossibleSiCycle() {
        PrerequisiteGraph g = dag();
        g.addEdge(a, c);
        assertThatThrownBy(() -> g.learningPath(c)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void plusCourtCheminEntreDeuxFormations() {
        assertThat(dag().findPath(c, a)).contains(List.of(c, b, a));
        assertThat(dag().findPath(a, c)).isEmpty();
    }

    @Test
    void supporteUneChaineTresProfondeSansDebordementDePile() {
        PrerequisiteGraph g = new PrerequisiteGraph();
        UUID first = UUID.randomUUID();
        UUID previous = first;
        for (int i = 0; i < 50_000; i++) {
            UUID next = UUID.randomUUID();
            g.addEdge(previous, next);
            previous = next;
        }
        assertThat(g.findCycle()).isEmpty();
        assertThat(g.wouldCreateCycle(previous, first)).isTrue();
    }

    @Test
    void retirerUnArcCasseLeCycle() {
        PrerequisiteGraph g = dag();
        g.addEdge(a, c);
        g.removeEdge(a, c);
        assertThat(g.findCycle()).isEmpty();
    }
}
