package com.codej.studenttaskmanager.user;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document("users")
public class User {

    @Id
    private String id;

    private String name;

    @Indexed(unique = true)
    private String email;

    private String passwordHash;

    @CreatedDate
    private Instant createdAt;

    private String role = "STUDENT";

    private List<String> courses = new ArrayList<>();

    /** On only after the address was confirmed through an emailed link. */
    private boolean dailyEmail;

    /** ISO date of the last morning email, so a repeated job run does not send twice. */
    private String lastDigestDay;
}
