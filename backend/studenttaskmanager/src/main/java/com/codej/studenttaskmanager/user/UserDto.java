package com.codej.studenttaskmanager.user;

import java.util.List;

public record UserDto(String id, String name, String email, List<String> courses, boolean dailyEmail) {

    public static UserDto from(User user) {
        List<String> courses = user.getCourses() == null ? List.of() : List.copyOf(user.getCourses());
        return new UserDto(user.getId(), user.getName(), user.getEmail(), courses, user.isDailyEmail());
    }
}
