package org.sid.exception;

/** Demande correcte, mais refusée par une règle de gestion (409). */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
