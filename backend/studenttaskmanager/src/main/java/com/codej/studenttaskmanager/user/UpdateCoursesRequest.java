package com.codej.studenttaskmanager.user;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateCoursesRequest(
        @NotNull @Size(max = 30) List<@NotBlank @Size(max = 50) String> courses) {
}
