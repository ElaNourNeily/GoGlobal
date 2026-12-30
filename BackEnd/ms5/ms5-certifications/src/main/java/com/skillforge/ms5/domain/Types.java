package com.skillforge.ms5.domain;

public final class Types {
    private Types() {}
    public enum Visibilite { PRIVEE, PUBLIQUE }
    public enum TypeRealisation { FORMATION, EVALUATION, COMPETITION, ATELIER, PROJET, AUTRE }
    public enum EtatCertificat { ACTIF, REVOQUE }
}
