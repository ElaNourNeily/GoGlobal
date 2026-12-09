package com.skillforge.ms5.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="certificats", uniqueConstraints={@UniqueConstraint(name="uk_certificat_code",columnNames="code"),@UniqueConstraint(name="uk_portfolio_type_certificat",columnNames={"portfolio_id","type_certification"})}, indexes=@Index(name="idx_certificat_portfolio",columnList="portfolio_id"))
public class Certificat {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="portfolio_id",nullable=false) private Portfolio portfolio;
    @Column(nullable=false,length=80) private String code;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private Types.EtatCertificat statut;
    @Column(name="type_certification",nullable=false,length=80) private String typeCertification;
    @Column(name="version_regles",nullable=false) private int versionRegles;
    @Column(name="emis_le",nullable=false) private Instant emisLe;
    @Column(name="revoque_le") private Instant revoqueLe;
    @Column(name="motif_revocation",length=500) private String motifRevocation;
    protected Certificat() {}
    public Certificat(Portfolio p,String code,String type,int version){this.id=UUID.randomUUID();this.portfolio=p;this.code=code;this.typeCertification=type;this.versionRegles=version;this.statut=Types.EtatCertificat.ACTIF;this.emisLe=Instant.now();}
    public void revoke(String motif){if(statut==Types.EtatCertificat.REVOQUE) return;statut=Types.EtatCertificat.REVOQUE;revoqueLe=Instant.now();motifRevocation=motif;}
    public UUID getId(){return id;} public Portfolio getPortfolio(){return portfolio;} public String getCode(){return code;} public Types.EtatCertificat getStatut(){return statut;} public String getTypeCertification(){return typeCertification;} public int getVersionRegles(){return versionRegles;} public Instant getEmisLe(){return emisLe;} public Instant getRevoqueLe(){return revoqueLe;}
}
