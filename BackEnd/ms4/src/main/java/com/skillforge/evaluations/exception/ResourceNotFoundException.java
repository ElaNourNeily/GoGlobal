package com.skillforge.evaluations.exception;

import java.util.UUID;

/**
 * Exception levée quand une ressource n'est pas trouvée (404).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resourceType, UUID id) {
        super(resourceType + " with id " + id + " not found");
    }

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
