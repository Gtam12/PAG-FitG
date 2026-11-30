package com.fitg.nutrition.controller;

import com.fitg.nutrition.dto.FoodEntryRequest;
import com.fitg.nutrition.dto.FoodEntryResponse;
import com.fitg.nutrition.service.FoodEntryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/food-entries")
@Tag(name = "Food entries")
public class FoodEntryController {

    @Autowired
    private FoodEntryService service;

    @GetMapping
    public List<FoodEntryResponse> getFoodEntries(@RequestParam(required = false)LocalDate date,@AuthenticationPrincipal Jwt jwt){
        return service.listForDay(UUID.fromString(jwt.getSubject()), date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FoodEntryResponse saveFoodEntry(@RequestBody @Valid FoodEntryRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.create(UUID.fromString(jwt.getSubject()),request);
    }

    @PutMapping("/{id}")
    public FoodEntryResponse updateFoodEntry(@RequestBody @Valid FoodEntryRequest request,@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt ) {
        return service.update(UUID.fromString(jwt.getSubject()), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFoodEntry(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
         service.delete(UUID.fromString(jwt.getSubject()), id);
    }




}
