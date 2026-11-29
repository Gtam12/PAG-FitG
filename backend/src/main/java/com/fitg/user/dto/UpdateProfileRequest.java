package com.fitg.user.dto;

import com.fitg.common.validation.ValidTimeZone;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 50) @Pattern(regexp = ".*\\S.*", message ="must not be blank") String displayName,
        @Min(500) @Max(10000) Integer dailyCalorieGoal,
        @ValidTimeZone String timezone
        ) {
}
