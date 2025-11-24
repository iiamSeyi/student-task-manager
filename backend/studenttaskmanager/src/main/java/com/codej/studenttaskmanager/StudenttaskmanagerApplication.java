package com.codej.studenttaskmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

@SpringBootApplication
@EnableMongoAuditing
public class StudenttaskmanagerApplication {

	public static void main(String[] args) {
		SpringApplication.run(StudenttaskmanagerApplication.class, args);
		System.out.println("#".repeat(10));
		System.out.println("API Started at localhost:8080");
		System.out.println("#".repeat(10));
	}

}
