package tn.esprit.ateliers;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ateliers")
public class Atelier {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;
    public UUID getId() { return id; }
    @Column(nullable = false, length = 200)
    public String titre;
    @Column(nullable = false)
    public UUID formationRef;
    @Column(nullable = false)
    public UUID responsableId;
    @Column(nullable = false, length = 100)
    public String salle;
    @Column(nullable = false)
    public LocalDateTime debut;
    @Column(nullable = false)
    public LocalDateTime fin;
    @Column(nullable = false)
    public int capacite;
    @Version
    public long version;
}

