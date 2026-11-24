package com.codej.studenttaskmanager.task;

import java.util.List;

import org.springframework.stereotype.Service;

import com.codej.studenttaskmanager.common.NotFoundException;

@Service
public class TaskService {

    private final TaskRepository repo;

    public TaskService(TaskRepository repo) {
        this.repo = repo;
    }

    public List<Task> list(String ownerId) {
        return repo.findByOwnerIdOrderByCreatedAtAsc(ownerId);
    }

    public Task get(String ownerId, String id) {
        return repo.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Task not found"));
    }

    public Task create(String ownerId, TaskRequest req) {
        Task task = Task.builder()
                .ownerId(ownerId)
                .title(req.title())
                .description(req.description())
                .course(req.course())
                .dueDate(req.dueDate())
                .priority(req.priority())
                .hasReminder(Boolean.TRUE.equals(req.hasReminder()))
                .reminderChannel(req.reminderChannel())
                .isShared(Boolean.TRUE.equals(req.isShared()))
                .completed(Boolean.TRUE.equals(req.completed()))
                .build();
        return repo.save(task);
    }

    public Task update(String ownerId, String id, TaskRequest req) {
        Task task = get(ownerId, id);
        task.setTitle(req.title());
        task.setDescription(req.description());
        task.setCourse(req.course());
        task.setDueDate(req.dueDate());
        task.setPriority(req.priority());
        if (req.reminderChannel() != null) {
            task.setReminderChannel(req.reminderChannel());
        }
        if (req.hasReminder() != null) {
            task.setHasReminder(req.hasReminder());
        }
        if (req.isShared() != null) {
            task.setShared(req.isShared());
        }
        if (req.completed() != null) {
            task.setCompleted(req.completed());
        }
        return repo.save(task);
    }

    public void delete(String ownerId, String id) {
        repo.delete(get(ownerId, id));
    }

    public List<Task> openTasks(String ownerId) {
        return repo.findByOwnerIdAndCompletedFalse(ownerId);
    }
}
