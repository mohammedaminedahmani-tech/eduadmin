package org.sid.exception;

/** L'élément demandé n'existe pas (404). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
