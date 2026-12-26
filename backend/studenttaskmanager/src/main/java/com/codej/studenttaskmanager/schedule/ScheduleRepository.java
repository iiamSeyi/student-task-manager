package com.codej.studenttaskmanager.schedule;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ScheduleRepository extends MongoRepository<Schedule, String> {

    Optional<Schedule> findByUserId(String userId);

    void deleteByUserId(String userId);
}
