package org.elis.ecommerce.exception;

/** Risorsa inesistente (o non visibile all'utente corrente). Mappata su HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " con id " + id + " non trovato");
    }
}
