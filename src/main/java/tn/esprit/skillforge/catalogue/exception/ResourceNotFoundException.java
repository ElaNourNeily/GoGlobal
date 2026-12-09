package tn.esprit.skillforge.catalogue.exception;

import java.util.UUID;

/** → HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String type, UUID id) {
        return new ResourceNotFoundException(type + " introuvable : " + id);
    }
}
