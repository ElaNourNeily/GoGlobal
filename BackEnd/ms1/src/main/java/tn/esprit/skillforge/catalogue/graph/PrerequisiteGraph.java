package tn.esprit.skillforge.catalogue.graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Graphe orienté des prérequis (algorithme avancé n°1 du MS1).
 * <p>
 * Un arc {@code formation → requis} signifie « la formation exige le requis ». Le graphe métier doit rester
 * un DAG (graphe orienté acyclique) : sinon aucune formation du cycle ne pourrait jamais être suivie.
 * <p>
 * Toutes les traversées sont ITÉRATIVES (pas de récursion) : un graphe profond ne peut pas provoquer de
 * {@link StackOverflowError}. Classe pure Java, sans dépendance Spring, donc facilement testable.
 */
public final class PrerequisiteGraph {

    /** Arc brut utilisé pour construire le graphe. */
    public record Edge(UUID formationId, UUID requisId) { }

    /** formation → ses prérequis directs. */
    private final Map<UUID, Set<UUID>> requires = new LinkedHashMap<>();
    /** requis → formations qui l'exigent directement. */
    private final Map<UUID, Set<UUID>> dependents = new LinkedHashMap<>();

    public static PrerequisiteGraph of(Collection<Edge> edges) {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        for (Edge edge : edges) {
            graph.addEdge(edge.formationId(), edge.requisId());
        }
        return graph;
    }

    public void addEdge(UUID formationId, UUID requisId) {
        requires.computeIfAbsent(formationId, k -> new LinkedHashSet<>()).add(requisId);
        requires.computeIfAbsent(requisId, k -> new LinkedHashSet<>());
        dependents.computeIfAbsent(requisId, k -> new LinkedHashSet<>()).add(formationId);
        dependents.computeIfAbsent(formationId, k -> new LinkedHashSet<>());
    }

    public void removeEdge(UUID formationId, UUID requisId) {
        Set<UUID> r = requires.get(formationId);
        if (r != null) {
            r.remove(requisId);
        }
        Set<UUID> d = dependents.get(requisId);
        if (d != null) {
            d.remove(formationId);
        }
    }

    // ------------------------------------------------------------------ requêtes simples

    public Set<UUID> directRequirements(UUID formationId) {
        return Collections.unmodifiableSet(requires.getOrDefault(formationId, Set.of()));
    }

    public Set<UUID> directDependents(UUID formationId) {
        return Collections.unmodifiableSet(dependents.getOrDefault(formationId, Set.of()));
    }

    /** Tous les prérequis, directs et indirects (fermeture transitive). */
    public Set<UUID> allRequirements(UUID formationId) {
        return reachable(formationId, requires);
    }

    /** Toutes les formations impactées si {@code formationId} change : celles qui l'exigent, directement ou non. */
    public Set<UUID> allDependents(UUID formationId) {
        return reachable(formationId, dependents);
    }

    // ------------------------------------------------------------------ détection de cycle

    /** Ajouter l'arc {@code formation → requis} crée-t-il un cycle ? (auto-référence incluse). */
    public boolean wouldCreateCycle(UUID formationId, UUID requisId) {
        return formationId.equals(requisId) || reaches(requisId, formationId);
    }

    /** Existe-t-il un chemin {@code from ⇒ to} en suivant les arcs « exige » ? */
    public boolean reaches(UUID from, UUID to) {
        return findPath(from, to).isPresent();
    }

    /** Plus court chemin {@code from ⇒ to} (BFS), extrémités incluses. */
    public Optional<List<UUID>> findPath(UUID from, UUID to) {
        if (from.equals(to)) {
            return Optional.of(List.of(from));
        }
        Map<UUID, UUID> parent = new HashMap<>();
        Deque<UUID> queue = new ArrayDeque<>();
        Set<UUID> seen = new LinkedHashSet<>();
        queue.add(from);
        seen.add(from);
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            for (UUID next : requires.getOrDefault(current, Set.of())) {
                if (!seen.add(next)) {
                    continue;
                }
                parent.put(next, current);
                if (next.equals(to)) {
                    List<UUID> path = new ArrayList<>();
                    for (UUID n = to; n != null; n = parent.get(n)) {
                        path.add(n);
                    }
                    Collections.reverse(path);
                    return Optional.of(path);
                }
                queue.add(next);
            }
        }
        return Optional.empty();
    }

    /**
     * Cherche un cycle dans tout le graphe (DFS à trois couleurs, itératif).
     *
     * @return le cycle sous la forme {@code [A, B, C, A]}, ou vide si le graphe est un DAG
     */
    public Optional<List<UUID>> findCycle() {
        Map<UUID, Integer> color = new HashMap<>(); // absent = blanc, 1 = gris (sur la pile), 2 = noir (terminé)
        for (UUID start : requires.keySet()) {
            if (color.containsKey(start)) {
                continue;
            }
            List<UUID> path = new ArrayList<>();
            Deque<Iterator<UUID>> iterators = new ArrayDeque<>();
            color.put(start, 1);
            path.add(start);
            iterators.push(requires.get(start).iterator());
            while (!iterators.isEmpty()) {
                Iterator<UUID> it = iterators.peek();
                if (it.hasNext()) {
                    UUID next = it.next();
                    Integer c = color.get(next);
                    if (c == null) {
                        color.put(next, 1);
                        path.add(next);
                        iterators.push(requires.getOrDefault(next, Set.of()).iterator());
                    } else if (c == 1) {
                        List<UUID> cycle = new ArrayList<>(path.subList(path.indexOf(next), path.size()));
                        cycle.add(next);
                        return Optional.of(cycle);
                    }
                } else {
                    color.put(path.remove(path.size() - 1), 2);
                    iterators.pop();
                }
            }
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------ parcours recommandé

    /**
     * Ordre d'apprentissage recommandé pour suivre {@code formationId} : tous ses prérequis (transitifs) d'abord,
     * puis la formation elle-même (tri topologique de Kahn).
     *
     * @throws IllegalStateException si le sous-graphe contient un cycle
     */
    public List<UUID> learningPath(UUID formationId) {
        Set<UUID> nodes = new LinkedHashSet<>(allRequirements(formationId));
        nodes.add(formationId);

        Map<UUID, Integer> pending = new LinkedHashMap<>();
        for (UUID node : nodes) {
            int count = 0;
            for (UUID req : requires.getOrDefault(node, Set.of())) {
                if (nodes.contains(req)) {
                    count++;
                }
            }
            pending.put(node, count);
        }

        Deque<UUID> ready = new ArrayDeque<>();
        pending.forEach((node, count) -> {
            if (count == 0) {
                ready.add(node);
            }
        });

        List<UUID> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            UUID node = ready.poll();
            order.add(node);
            for (UUID dependent : dependents.getOrDefault(node, Set.of())) {
                if (nodes.contains(dependent)) {
                    int left = pending.merge(dependent, -1, Integer::sum);
                    if (left == 0) {
                        ready.add(dependent);
                    }
                }
            }
        }
        if (order.size() != nodes.size()) {
            throw new IllegalStateException("Cycle détecté dans les prérequis : parcours impossible.");
        }
        return order;
    }

    // ------------------------------------------------------------------ interne

    private static Set<UUID> reachable(UUID start, Map<UUID, Set<UUID>> adjacency) {
        Set<UUID> result = new LinkedHashSet<>();
        Deque<UUID> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            for (UUID next : adjacency.getOrDefault(current, Set.of())) {
                if (!next.equals(start) && result.add(next)) {
                    queue.add(next);
                }
            }
        }
        return result;
    }
}
