package com.fitg.activity.dto;


import com.fitg.activity.model.ActivityType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;



public record ActivityRequest(
        @NotNull ActivityType type,
        @Size(max=200)String name,
        @NotNull Instant startedAt,
        @NotNull @Positive @Max(86400) Integer durationInSeconds,
        @PositiveOrZero@Digits(integer = 8, fraction=1)BigDecimal distanceInMeters,
        @PositiveOrZero @Max(20000) Integer activeCalories,
        @Min(20) @Max(250) Integer averageHeartRate
        ) {
}
