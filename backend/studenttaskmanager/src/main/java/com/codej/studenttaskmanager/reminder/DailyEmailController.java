package com.codej.studenttaskmanager.reminder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.codej.studenttaskmanager.common.UnauthorizedException;
import com.codej.studenttaskmanager.config.MailProperties;
import com.codej.studenttaskmanager.reminder.DailyEmailService.RunResult;
import com.codej.studenttaskmanager.reminder.EmailLinks.Action;
import com.codej.studenttaskmanager.user.UserDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
public class DailyEmailController {

    public record LinkRequest(@NotBlank @Size(max = 500) String token) {
    }

    private final DailyEmailService service;
    private final MailProperties props;

    public DailyEmailController(DailyEmailService service, MailProperties props) {
        this.service = service;
        this.props = props;
    }

    @PostMapping("/api/users/me/daily-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestConfirmation(@AuthenticationPrincipal Jwt jwt) {
        service.requestConfirmation(jwt.getSubject());
    }

    @DeleteMapping("/api/users/me/daily-email")
    public UserDto turnOff(@AuthenticationPrincipal Jwt jwt) {
        return UserDto.from(service.turnOff(jwt.getSubject()));
    }

    /** Public: the signed token from the email is the proof, so no login is needed. */
    @PostMapping("/api/email-links")
    public Map<String, Boolean> useLink(@Valid @RequestBody LinkRequest request) {
        return Map.of("dailyEmail", service.useLink(request.token()) == Action.CONFIRM);
    }

    /** Called by the scheduled GitHub workflow. A 502 makes it retry the people whose email failed. */
    @PostMapping("/api/jobs/daily-email")
    public ResponseEntity<RunResult> run(
            @RequestHeader(name = "X-Job-Secret", defaultValue = "") String secret) {
        String expected = props.jobSecret();
        if (expected == null || expected.isBlank() || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), secret.getBytes(StandardCharsets.UTF_8))) {
            throw new UnauthorizedException("Authentication required");
        }
        RunResult result = service.sendAll();
        return ResponseEntity.status(result.failed() > 0 ? HttpStatus.BAD_GATEWAY : HttpStatus.OK).body(result);
    }
}
