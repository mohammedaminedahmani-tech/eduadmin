package org.sid.web;

import java.util.Map;
import java.util.TreeMap;

import org.sid.dto.ApiError;
import org.sid.exception.BusinessException;
import org.sid.exception.InvalidInputException;
import org.sid.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Transforme toutes les exceptions en réponses JSON claires, au même format. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ===================== Erreurs métier =====================

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<Object> notFound(NotFoundException e, WebRequest request) {
        return respond(HttpStatus.NOT_FOUND, e.getMessage(), null, request);
    }

    @ExceptionHandler(InvalidInputException.class)
    ResponseEntity<Object> invalidInput(InvalidInputException e, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, e.getMessage(), null, request);
    }

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<Object> business(BusinessException e, WebRequest request) {
        return respond(HttpStatus.CONFLICT, e.getMessage(), null, request);
    }

    // ===================== Base de données =====================

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> integrity(DataIntegrityViolationException e, WebRequest request) {
        log.warn("Contrainte de base de données : {}", e.getMostSpecificCause().getMessage());
        return respond(HttpStatus.CONFLICT,
                "Opération impossible : cette donnée existe déjà ou est utilisée ailleurs", null, request);
    }

    /** Deux utilisateurs ont traité le même dossier en même temps. */
    @ExceptionHandler(ConcurrencyFailureException.class)
    ResponseEntity<Object> concurrency(ConcurrencyFailureException e, WebRequest request) {
        return respond(HttpStatus.CONFLICT,
                "Ce dossier vient d'être modifié par un autre utilisateur, rechargez la page", null, request);
    }

    // ===================== Autres erreurs =====================

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception e, WebRequest request) throws Exception {
        // Les 401 et 403 sont gérés par Spring Security (voir SecurityErrorHandler)
        if (e instanceof AccessDeniedException || e instanceof AuthenticationException) {
            throw e;
        }
        log.error("Erreur inattendue", e);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue", null, request);
    }

    /** Formulaire invalide : un message par champ. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> fields = new TreeMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return respond(HttpStatus.BAD_REQUEST, "Certains champs sont invalides", fields, request);
    }

    /** Erreurs levées par Spring MVC (paramètre manquant, JSON illisible, URL inconnue...). */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        String message = e instanceof ResponseStatusException r && r.getReason() != null
                ? r.getReason()
                : switch (status.value()) {
                    case 400 -> "Requête invalide : paramètre manquant ou mal formé";
                    case 404 -> "Adresse introuvable";
                    case 405 -> "Méthode HTTP non autorisée pour cette adresse";
                    case 413 -> "Le fichier est trop volumineux (5 Mo maximum)";
                    case 415 -> "Format de données non pris en charge";
                    default -> status.getReasonPhrase();
                };
        return respond(status, message, null, request);
    }

    private ResponseEntity<Object> respond(HttpStatus status, String message,
                                           Map<String, String> fields, WebRequest request) {
        String path = ((ServletWebRequest) request).getRequest().getRequestURI();
        return ResponseEntity.status(status).body(ApiError.of(status, message, path, fields));
    }
}
