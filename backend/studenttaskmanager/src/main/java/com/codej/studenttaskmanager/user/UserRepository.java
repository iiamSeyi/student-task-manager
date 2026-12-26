package com.codej.studenttaskmanager.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByDailyEmailTrue();

    /** Atomically marks the day's email as taken. Returns 0 if it already was, or the email is off. */
    @Query("{ '_id': ?0, 'dailyEmail': true, 'lastDigestDay': { '$ne': ?1 } }")
    @Update("{ '$set': { 'lastDigestDay': ?1 } }")
    long claimDigest(String id, String day);

    @Query("{ '_id': ?0 }")
    @Update("{ '$unset': { 'lastDigestDay': '' } }")
    void releaseDigest(String id);
}
