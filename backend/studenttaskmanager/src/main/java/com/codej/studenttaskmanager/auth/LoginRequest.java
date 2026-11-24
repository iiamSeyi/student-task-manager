package com.codej.studenttaskmanager.auth;

import com.codej.studenttaskmanager.common.MaxUtf8Bytes;

import jakarta.validation.constraints.NotBlank;


public record LoginRequest(@NotBlank String email, @NotBlank @MaxUtf8Bytes(72) String password) {
}
