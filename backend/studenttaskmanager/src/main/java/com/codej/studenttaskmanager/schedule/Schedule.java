package com.codej.studenttaskmanager.schedule;

import com.codej.studenttaskmanager.priority.RankingSource;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("schedules")
public class Schedule {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    private RankingSource source;
    private Instant generatedAt;
    private LocalDate windowStart;
    private int hoursPerDay;
    private List<StudySession> sessions;
}
