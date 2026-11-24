package com.codej.studenttaskmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class StudenttaskmanagerApplication {

	public static void main(String[] args) {
		SpringApplication.run(StudenttaskmanagerApplication.class, args);
		System.out.println("#".repeat(10));
		System.out.println("API Started at localhost:8080");
		System.out.println("#".repeat(10));
	}

}
