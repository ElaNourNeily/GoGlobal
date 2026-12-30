package com.skillforge.ms5.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity @Table(name="portfolios", indexes=@Index(name="idx_portfolio_user", columnList="user_id"))
public class Portfolio {
    @Id private UUID id;
    @Column(name="user_id", nullable=false, updatable=false) private UUID userId;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private Types.Visibilite visibilite;
    @Column(name="mis_a_jour_le", nullable=false) private Instant misAJourLe;
    @Column(nullable=false) private boolean publie;
    @OneToMany(mappedBy="portfolio", cascade=CascadeType.ALL, orphanRemoval=true) private List<Realisation> realisations=new ArrayList<>();
    @OneToMany(mappedBy="portfolio", cascade=CascadeType.ALL, orphanRemoval=true) private List<Certificat> certificats=new ArrayList<>();
    protected Portfolio() {}
    public Portfolio(UUID userId, Types.Visibilite visibilite) { this.id=UUID.randomUUID(); this.userId=userId; this.visibilite=visibilite; this.misAJourLe=Instant.now(); this.publie=false; }
    @PreUpdate void touch(){misAJourLe=Instant.now();}
    public void update(Types.Visibilite v){this.visibilite=v;touch();}
    public void publish(){publie=true;touch();}
    public UUID getId(){return id;} public UUID getUserId(){return userId;} public Types.Visibilite getVisibilite(){return visibilite;} public Instant getMisAJourLe(){return misAJourLe;} public boolean isPublie(){return publie;}
}
