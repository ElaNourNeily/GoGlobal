package com.skillforge.ms5.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="regles_certification", uniqueConstraints=@UniqueConstraint(name="uk_regle_type_version",columnNames={"type_certification","version"}))
public class RegleCertification {
    @Id private UUID id;
    @Column(name="type_certification",nullable=false,length=80) private String typeCertification;
    @Column(nullable=false) private int version;
    @Column(nullable=false) private int preuvesRequises;
    @Column(nullable=false) private int evaluationsRequises;
    @Column(nullable=false) private boolean active;
    @Column(nullable=false,length=500) private String description;
    @Column(name="cree_le",nullable=false) private Instant creeLe;
    protected RegleCertification() {}
    public RegleCertification(String type,int version,int proofs,int assessments,String description){this.id=UUID.randomUUID();this.typeCertification=type;this.version=version;this.preuvesRequises=proofs;this.evaluationsRequises=assessments;this.active=true;this.description=description;this.creeLe=Instant.now();}
    public void deactivate(){active=false;} public UUID getId(){return id;} public String getTypeCertification(){return typeCertification;} public int getVersion(){return version;} public int getPreuvesRequises(){return preuvesRequises;} public int getEvaluationsRequises(){return evaluationsRequises;} public boolean isActive(){return active;} public String getDescription(){return description;}
}
