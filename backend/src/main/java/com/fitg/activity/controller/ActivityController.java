package com.fitg.activity.controller;

import com.fitg.activity.dto.ActivityRequest;
import com.fitg.activity.dto.ActivityResponse;
import com.fitg.activity.dto.ActivityTypeResponse;
import com.fitg.activity.service.ActivityService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Tag(name="Activities")
@RequiredArgsConstructor
public class ActivityController {


    private final ActivityService service;

    @GetMapping(value = "/activities")
    public List<ActivityResponse> getActivities(@RequestParam LocalDate from, @RequestParam LocalDate to, @AuthenticationPrincipal Jwt jwt){
        return service.listOfActivities(UUID.fromString(jwt.getSubject()), from, to);
    }


    @PostMapping("/activities")
    @ResponseStatus(HttpStatus.CREATED)
    public ActivityResponse saveActivities(@RequestBody @Valid ActivityRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.create(UUID.fromString(jwt.getSubject()), request);
    }


    @PutMapping("/activities/{id}")
    public ActivityResponse updateActivity(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestBody @Valid ActivityRequest request) {
        return service.update(UUID.fromString(jwt.getSubject()),id, request);
    }


    @DeleteMapping("/activities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteActivity(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id ) {
        service.delete(UUID.fromString(jwt.getSubject()), id);
    }


    @GetMapping("/activity-types")
    public List<ActivityTypeResponse> getActivityTypes() {
        return service.getActivityTypes();
    }


}
