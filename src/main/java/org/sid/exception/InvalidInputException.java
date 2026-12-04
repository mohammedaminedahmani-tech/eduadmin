package org.sid.exception;

/** Donnée envoyée incorrecte (400). */
public class InvalidInputException extends RuntimeException {

    public InvalidInputException(String message) {
        super(message);
    }
}
