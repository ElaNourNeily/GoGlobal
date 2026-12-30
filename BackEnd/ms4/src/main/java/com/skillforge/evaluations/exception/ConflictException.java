package com.skillforge.evaluations.exception;

/**
 * Exception levée en cas de conflit métier (409).
 * Exemple : tentative de supprimer une évaluation publiée.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
