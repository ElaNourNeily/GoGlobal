package com.skillforge.competitions.enums;

public enum Difficulte {

    FACILE(1),
    MOYEN(2),
    DIFFICILE(3),
    EXPERT(4);

    private final int poids;

    Difficulte(int poids) {
        this.poids = poids;
    }

    public int getPoids() {
        return poids;
    }
}