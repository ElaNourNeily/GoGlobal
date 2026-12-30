package tn.esprit.ateliers.atelier;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "salles")
public class Salle {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    public UUID getId() { return id; }

    @Column(nullable = false, unique = true, length = 100)
    String nom;

    @Column(nullable = false)
    int capacite;
}
