package com.fitg.nutrition.repository;

import com.fitg.nutrition.model.FoodEntry;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FoodEntryRepository extends CrudRepository<FoodEntry, UUID> {

    @Query("""
                    select f from FoodEntry f
                    where f.userId = :userId
                    and f.eatenAt >= :from
                    and f.eatenAt <  :to
                    order by f.eatenAt
            """
           )
    List<FoodEntry> findForUserBetween(UUID userId, Instant from, Instant to);

    Optional<FoodEntry> findByIdAndUserId(UUID id, UUID userId);
}
