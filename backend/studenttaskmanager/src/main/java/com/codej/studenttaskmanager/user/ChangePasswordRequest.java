package com.codej.studenttaskmanager.user;

import com.codej.studenttaskmanager.common.MaxUtf8Bytes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 8) @MaxUtf8Bytes(72) String newPassword) {
}
