package com.fitg.activity.dto;

import com.fitg.activity.model.Activity;
import com.fitg.activity.model.ActivitySource;
import com.fitg.activity.model.ActivityType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ActivityResponse(
        UUID id, ActivitySource source, ActivityType type, String name, Instant startedAt,
        Integer durationInSeconds, BigDecimal distanceInMeters, Integer activeCalories, Integer averageHeartRate
) {

    public static ActivityResponse from(Activity a) {
        return new ActivityResponse(a.getId(), a.getSource(), a.getType(), a.getName(), a.getStartedAt(),
        a.getDurationInSeconds(), a.getDistanceInMeters(), a.getActiveCalories(),
                a.getAverageHeartRate());
    }
}



