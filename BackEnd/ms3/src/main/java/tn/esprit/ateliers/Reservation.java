package tn.esprit.ateliers;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "reservations", uniqueConstraints = @UniqueConstraint(columnNames = {"atelier_id", "etudiant_id"}))
public class Reservation {
    public enum Statut { CONFIRMEE, ANNULEE }
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atelier_id", nullable = false)
    Atelier atelier;
    @Column(name = "etudiant_id", nullable = false)
    public UUID etudiantId;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    public Statut statut;
    @Version
    public long version;
}
