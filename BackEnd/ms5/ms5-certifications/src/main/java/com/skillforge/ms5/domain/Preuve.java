package com.skillforge.ms5.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="preuves", indexes=@Index(name="idx_preuve_realisation", columnList="realisation_id"))
public class Preuve {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="realisation_id", nullable=false) private Realisation realisation;
    @Column(nullable=false,length=64) private String empreinte;
    @Column(nullable=false,length=1000) private String lien;
    @Column(name="cree_le",nullable=false) private Instant creeLe;
    protected Preuve() {}
    public Preuve(Realisation realisation,String empreinte,String lien){this.id=UUID.randomUUID();this.realisation=realisation;this.empreinte=empreinte;this.lien=lien;this.creeLe=Instant.now();}
    public UUID getId(){return id;} public Realisation getRealisation(){return realisation;} public String getEmpreinte(){return empreinte;} public String getLien(){return lien;} public Instant getCreeLe(){return creeLe;}
}
