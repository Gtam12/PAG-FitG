package com.fitg.activity.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import com.fitg.activity.model.Activity;

public interface ActivityRepository extends CrudRepository<Activity, UUID> {

    @Query("""
            select a from Activity a
            where a.userId = :userId
            and a.startedAt >= :from
            and a.startedAt < :to
            order by a.startedAt
            """)
    List<Activity> findForUserBetween(UUID userId, Instant from, Instant to);

    Optional<Activity> findByIdAndUserId(UUID id, UUID userId);

}
