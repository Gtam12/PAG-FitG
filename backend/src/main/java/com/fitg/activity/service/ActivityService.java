package com.fitg.activity.service;

import com.fitg.activity.dto.ActivityRequest;
import com.fitg.activity.dto.ActivityResponse;
import com.fitg.activity.dto.ActivityTypeResponse;
import com.fitg.activity.exception.ActivityNotFoundException;
import com.fitg.activity.exception.InvalidDateRangeException;
import com.fitg.activity.model.Activity;
import com.fitg.activity.model.ActivitySource;
import com.fitg.activity.model.ActivityType;
import com.fitg.activity.repository.ActivityRepository;
import com.fitg.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class ActivityService {

     private final ActivityRepository activityRepository;

     private final UserService userService;




    @Transactional(readOnly = true)
    public List<ActivityResponse> listOfActivities(UUID id, LocalDate from, LocalDate to) {
        if(ChronoUnit.DAYS.between(from, to) + 1 > 92) throw new InvalidDateRangeException("Range can be at most 92 days");
        if(to.isBefore(from))
            throw new InvalidDateRangeException("From date must be on or before to date");

        ZoneId zone = userService.zoneOf(id);
        Instant start = from.atStartOfDay(zone).toInstant();
        Instant end   = to.plusDays(1).atStartOfDay(zone).toInstant();   // makes `to` inclusive
        return activityRepository.findForUserBetween(id, start , end).stream().map(ActivityResponse::from).toList();
    }


    @Transactional
    public ActivityResponse create(UUID userId, ActivityRequest request) {
        Activity activity = new Activity(userId, ActivitySource.MANUAL);
        applyFields(activity, request);
        return  ActivityResponse.from(activityRepository.save(activity));
    }

    @Transactional
    public ActivityResponse update(UUID userId, UUID id, ActivityRequest request) {
        Activity activity = activityRepository.findByIdAndUserId(id, userId).orElseThrow(ActivityNotFoundException::new);
        applyFields(activity, request);
        return  ActivityResponse.from(activity);
    }


    @Transactional
    public void delete(UUID userId, UUID id) {
        Activity activity = activityRepository.findByIdAndUserId(id, userId).orElseThrow(ActivityNotFoundException::new);
        activityRepository.delete(activity);
    }


    public List<ActivityTypeResponse> getActivityTypes() {
       return  Arrays.stream(ActivityType.values()).map(ActivityTypeResponse::from).toList();
    }

    private static void applyFields(Activity a, ActivityRequest r) {
        a.setName((r.name() == null || r.name().isBlank()) ? r.type().displayName() : r.name().trim());
        a.setType(r.type());
        a.setDistanceInMeters(r.distanceInMeters());
        a.setAverageHeartRate(r.averageHeartRate());
        a.setDurationInSeconds(r.durationInSeconds());
        a.setActiveCalories(r.activeCalories());
        a.setStartedAt(r.startedAt());
    }
}
