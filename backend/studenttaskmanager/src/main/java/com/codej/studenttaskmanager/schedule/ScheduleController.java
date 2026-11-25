package com.codej.studenttaskmanager.schedule;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    static final int DEFAULT_HOURS_PER_DAY = 2;

    private final ScheduleService service;

    public ScheduleController(ScheduleService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    public ScheduleResponse generate(@AuthenticationPrincipal Jwt jwt,
            @RequestBody(required = false) @Valid GenerateScheduleRequest request) {
        int hours = request == null || request.hoursPerDay() == null
                ? DEFAULT_HOURS_PER_DAY : request.hoursPerDay();
        return service.generate(jwt.getSubject(), hours);
    }

    @GetMapping
    public ScheduleResponse latest(@AuthenticationPrincipal Jwt jwt) {
        return service.latest(jwt.getSubject());
    }
}
