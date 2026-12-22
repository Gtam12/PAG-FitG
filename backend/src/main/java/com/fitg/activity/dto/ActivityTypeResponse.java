package com.fitg.activity.dto;

import com.fitg.activity.model.ActivityType;

public record ActivityTypeResponse(
        String code, String displayName
) {

    public static ActivityTypeResponse from(ActivityType a) {
        return new ActivityTypeResponse(a.name() ,a.displayName());
    }
}
