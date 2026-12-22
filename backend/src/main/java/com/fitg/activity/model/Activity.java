package com.fitg.activity.model;


import com.fitg.common.model.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="activities")
@Setter
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Activity extends BaseEntity {


    @Setter(AccessLevel.NONE) @Column(nullable = false) private UUID userId;
    @Setter(AccessLevel.NONE) @Enumerated(EnumType.STRING) @Column(nullable = false) private ActivitySource source;
    @Setter(AccessLevel.NONE) @Column(name = "external_id") private String externalId;


    public Activity(UUID userId, ActivitySource source){
            this.userId = userId;
            this.source = source;
    }

    @Enumerated(EnumType.STRING) @Column(nullable = false) private ActivityType type;

    @Column(nullable = false) private String name;

    @Column(name="started_at",nullable = false) private Instant startedAt;

    @Column(name = "duration_sec", nullable = false) private Integer durationInSeconds;

    @Column(name = "distance_m") private BigDecimal distanceInMeters;

    @Column(name = "active_calories") private Integer activeCalories;

    @Column(name = "avg_heart_rate") private Integer averageHeartRate;


}

