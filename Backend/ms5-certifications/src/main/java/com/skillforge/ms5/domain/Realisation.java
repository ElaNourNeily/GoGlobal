package com.skillforge.ms5.domain;

import jakarta.persistence.*;
import java.util.*;

@Entity @Table(name="realisations", indexes=@Index(name="idx_realisation_portfolio", columnList="portfolio_id"))
public class Realisation {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="portfolio_id", nullable=false) private Portfolio portfolio;
    @Column(name="source_ref", nullable=false, length=200) private String sourceRef;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private Types.TypeRealisation type;
    @Column(nullable=false) private boolean brouillon=true;
    @OneToMany(mappedBy="realisation", cascade=CascadeType.ALL, orphanRemoval=true) private List<Preuve> preuves=new ArrayList<>();
    protected Realisation() {}
    public Realisation(Portfolio portfolio,String sourceRef,Types.TypeRealisation type){this.id=UUID.randomUUID();this.portfolio=portfolio;this.sourceRef=sourceRef;this.type=type;}
    public void update(String sourceRef,Types.TypeRealisation type){this.sourceRef=sourceRef;this.type=type;}
    public void publish(){brouillon=false;}
    public UUID getId(){return id;} public Portfolio getPortfolio(){return portfolio;} public String getSourceRef(){return sourceRef;} public Types.TypeRealisation getType(){return type;} public boolean isBrouillon(){return brouillon;}
}
