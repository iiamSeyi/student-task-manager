package com.codej.studenttaskmanager.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserDto me(@AuthenticationPrincipal Jwt jwt) {
        return UserDto.from(userService.get(jwt.getSubject()));
    }

    @PutMapping
    public UserDto updateName(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateNameRequest request) {
        return UserDto.from(userService.updateName(jwt.getSubject(), request.name()));
    }

    @PutMapping("/courses")
    public UserDto updateCourses(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateCoursesRequest request) {
        return UserDto.from(userService.updateCourses(jwt.getSubject(), request.courses()));
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(jwt.getSubject(), request.currentPassword(), request.newPassword());
    }

    /** POST, not DELETE: it needs the password in a body, which some proxies drop from DELETE requests. */
    @PostMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeleteAccountRequest request) {
        userService.deleteAccount(jwt.getSubject(), request.password());
    }
}
