package tn.esprit.skillforge.catalogue.exception;

/** État incompatible avec l'opération demandée (règle métier violée) → HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
