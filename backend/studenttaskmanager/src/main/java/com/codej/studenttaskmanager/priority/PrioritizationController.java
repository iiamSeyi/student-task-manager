package com.codej.studenttaskmanager.priority;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks/prioritized")
public class PrioritizationController {

    private final PrioritizationService service;

    public PrioritizationController(PrioritizationService service) {
        this.service = service;
    }

    @GetMapping
    public PrioritizedResponse prioritized(@AuthenticationPrincipal Jwt jwt) {
        return service.prioritize(jwt.getSubject());
    }
}
