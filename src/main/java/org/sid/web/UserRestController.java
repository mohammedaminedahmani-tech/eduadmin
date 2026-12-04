package org.sid.web;

import org.sid.dto.EnabledRequest;
import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.UserDto;
import org.sid.dto.UserRequest;
import org.sid.entites.Role;
import org.sid.service.UserService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Comptes utilisateurs : réservés à l'administrateur. */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserRestController {

    private final UserService userService;

    @GetMapping
    public PageResponse<UserDto> search(@RequestParam(required = false) String search,
                                        @RequestParam(required = false) Role role,
                                        @RequestParam(required = false) Boolean enabled,
                                        @ParameterObject PageQuery query) {
        return userService.search(search, role, enabled, query);
    }

    @GetMapping("/{id}")
    public UserDto findById(@PathVariable Long id) {
        return userService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@Valid @RequestBody UserRequest request) {
        return userService.create(request);
    }

    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return userService.update(id, request);
    }

    /** Active ou désactive un compte. */
    @PatchMapping("/{id}/enabled")
    public UserDto setEnabled(@PathVariable Long id, @Valid @RequestBody EnabledRequest request) {
        return userService.setEnabled(id, request.enabled());
    }
}
