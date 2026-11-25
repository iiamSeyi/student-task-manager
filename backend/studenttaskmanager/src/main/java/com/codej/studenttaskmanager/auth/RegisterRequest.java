package com.codej.studenttaskmanager.auth;

import com.codej.studenttaskmanager.common.MaxUtf8Bytes;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8) @MaxUtf8Bytes(72) String password) {
}
