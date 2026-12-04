package org.sid.web;

import org.sid.dto.DashboardDto;
import org.sid.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardRestController {

    private final DashboardService dashboardService;

    /** Chiffres et graphiques adaptés au rôle connecté. */
    @GetMapping
    public DashboardDto get() {
        return dashboardService.get();
    }
}
