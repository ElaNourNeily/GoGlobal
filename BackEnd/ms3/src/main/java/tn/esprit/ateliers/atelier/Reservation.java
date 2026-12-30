package tn.esprit.ateliers.atelier;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "reservations", uniqueConstraints = @UniqueConstraint(columnNames = {"atelier_id", "etudiant_id"}))
public class Reservation {
    public enum Statut { CONFIRMEE, ANNULEE }
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atelier_id", nullable = false)
    Atelier atelier;
    @Column(name = "etudiant_id", nullable = false)
    UUID etudiantId;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    Statut statut;
    public enum Presence { PRESENT, ABSENT }
    @Enumerated(EnumType.STRING)
    Presence presence;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creneau_id")
    Creneau creneau;
    @Version
    long version;
}
