package com.codej.studenttaskmanager.task;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface TaskRepository extends MongoRepository<Task, String> {

    List<Task> findByOwnerIdOrderByCreatedAtAsc(String ownerId);

    Optional<Task> findByIdAndOwnerId(String id, String ownerId);

    List<Task> findByOwnerIdAndCompletedFalse(String ownerId);

    void deleteByOwnerId(String ownerId);
}
