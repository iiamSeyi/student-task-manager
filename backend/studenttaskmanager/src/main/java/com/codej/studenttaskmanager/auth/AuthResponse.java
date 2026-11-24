package com.codej.studenttaskmanager.auth;

import com.codej.studenttaskmanager.user.UserDto;

public record AuthResponse(String token, UserDto user) {
}
