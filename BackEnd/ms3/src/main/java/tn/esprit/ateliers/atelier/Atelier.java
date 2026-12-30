package tn.esprit.ateliers.atelier;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ateliers")
public class Atelier {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    public UUID getId() { return id; }
    @Column(nullable = false, length = 200)
    String titre;
    @Column(nullable = false)
    UUID formationRef;
    @Column(nullable = false)
    UUID responsableId;
    @Column(nullable = false, length = 100)
    String salle;
    @Column(nullable = false)
    LocalDateTime debut;
    @Column(nullable = false)
    LocalDateTime fin;
    @Column(nullable = false)
    int capacite;
    LocalDateTime presencesValideesLe;
    @Version
    long version;
}
