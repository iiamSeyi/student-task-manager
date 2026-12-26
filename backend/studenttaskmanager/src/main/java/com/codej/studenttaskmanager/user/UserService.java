package com.codej.studenttaskmanager.user;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.codej.studenttaskmanager.common.InvalidPasswordException;
import com.codej.studenttaskmanager.common.UnauthorizedException;
import com.codej.studenttaskmanager.schedule.ScheduleRepository;
import com.codej.studenttaskmanager.task.TaskRepository;

@Service
public class UserService {

    private final UserRepository users;
    private final TaskRepository tasks;
    private final ScheduleRepository schedules;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, TaskRepository tasks, ScheduleRepository schedules,
            PasswordEncoder passwordEncoder) {
        this.users = users;
        this.tasks = tasks;
        this.schedules = schedules;
        this.passwordEncoder = passwordEncoder;
    }

    public User get(String userId) {
        return users.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
    }

    public User updateName(String userId, String name) {
        User user = get(userId);
        user.setName(name.trim());
        return users.save(user);
    }

    /** Replaces the course list, dropping duplicates that differ only in case or outer spaces. */
    public User updateCourses(String userId, List<String> courses) {
        User user = get(userId);
        List<String> unique = new ArrayList<>();
        for (String course : courses) {
            String name = course.trim();
            if (unique.stream().noneMatch(name::equalsIgnoreCase)) {
                unique.add(name);
            }
        }
        user.setCourses(unique);
        return users.save(user);
    }

    public void changePassword(String userId, String currentPassword, String newPassword) {
        User user = get(userId);
        requirePassword(user, currentPassword);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
    }

    /** Deletes the user last, so a failure part-way leaves an account that can retry. */
    public void deleteAccount(String userId, String password) {
        requirePassword(get(userId), password);
        tasks.deleteByOwnerId(userId);
        schedules.deleteByUserId(userId);
        users.deleteById(userId);
    }

    private void requirePassword(User user, String password) {
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new InvalidPasswordException();
        }
    }
}
