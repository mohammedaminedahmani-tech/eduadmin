package org.sid.dto;

import java.util.Map;

import org.sid.exception.InvalidInputException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Paramètres communs aux listes : ?page=0&size=10&sort=lastName,desc
 * Seules les colonnes prévues par chaque liste peuvent servir au tri.
 */
public record PageQuery(Integer page, Integer size, String sort) {

    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 100;

    /**
     * @param columns     nom public de la colonne -> propriété JPA
     * @param defaultSort tri appliqué si rien n'est demandé (ex : "lastName,asc")
     */
    public Pageable toPageable(Map<String, String> columns, String defaultSort) {
        int pageNumber = page == null ? 0 : Math.max(page, 0);
        int pageSize = size == null ? DEFAULT_SIZE : Math.min(Math.max(size, 1), MAX_SIZE);

        String[] parts = (sort == null || sort.isBlank() ? defaultSort : sort).split(",", 2);
        String property = columns.get(parts[0].trim());
        if (property == null) {
            throw new InvalidInputException("Tri impossible sur la colonne : " + parts[0]);
        }
        boolean descending = parts.length > 1 && parts[1].trim().equalsIgnoreCase("desc");
        // Le tri secondaire par id garde un ordre stable d'une page à l'autre
        return PageRequest.of(pageNumber, pageSize,
                Sort.by(descending ? Sort.Direction.DESC : Sort.Direction.ASC, property).and(Sort.by("id")));
    }

    /** Prépare un mot-clé pour une recherche LIKE insensible à la casse. */
    public static String like(String search) {
        return "%" + (search == null ? "" : search.trim().toLowerCase()) + "%";
    }
}
