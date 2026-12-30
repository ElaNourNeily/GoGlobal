package tn.esprit.ateliers.atelier;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "creneaux")
class Creneau {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, unique = true)
    Atelier atelier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false)
    Salle salle;

    public UUID getId() { return id; }

    Creneau() {}

    Creneau(Atelier atelier) {
        this.atelier = atelier;
    }
}
