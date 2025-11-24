package com.codej.studenttaskmanager.repository;

import org.springframework.stereotype.Repository;

import com.codej.studenttaskmanager.model.User;

import org.springframework.data.mongodb.repository.MongoRepository;

@Repository
public interface UserRepository extends MongoRepository<User, String> {
}
