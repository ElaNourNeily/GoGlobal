package tn.esprit.skillforge.catalogue.exception;

/** Requête sémantiquement invalide (au-delà de la validation des champs) → HTTP 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
