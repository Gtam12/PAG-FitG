package com.fitg.nutrition.service;


import com.fitg.nutrition.dto.FoodEntryRequest;
import com.fitg.nutrition.dto.FoodEntryResponse;
import com.fitg.nutrition.exception.FoodEntryNotFoundException;
import com.fitg.nutrition.model.FoodEntry;
import com.fitg.nutrition.repository.FoodEntryRepository;
import com.fitg.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
public class FoodEntryService {

    @Autowired
    private FoodEntryRepository foodEntryRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private Clock clock;


    @Transactional(readOnly = true)
    public List<FoodEntryResponse> listForDay(UUID userId, LocalDate date) {
        ZoneId zone = userService.zoneOf(userId);
        LocalDate day = (date != null ) ? date : LocalDate.now(clock.withZone(zone));
        Instant from = day.atStartOfDay(zone).toInstant();
        Instant to = day.plusDays(1).atStartOfDay(zone).toInstant();
        return foodEntryRepository.findForUserBetween(userId, from , to).stream().map(FoodEntryResponse::from).toList();
    }


    @Transactional
   public FoodEntryResponse create(UUID userId, FoodEntryRequest request) {
        FoodEntry entry = new FoodEntry(userId, request.eatenAt(), request.mealType(), request.name().trim(), request.calories());
        applyFields(entry, request);
        return FoodEntryResponse.from(foodEntryRepository.save(entry));
    }

    @Transactional
    public FoodEntryResponse update(UUID userId, UUID id, FoodEntryRequest request) {
        FoodEntry entry = foodEntryRepository.findByIdAndUserId(id, userId).orElseThrow(FoodEntryNotFoundException::new);
        applyFields(entry, request);
        return FoodEntryResponse.from(entry);
    }

    @Transactional
    public void delete(UUID userId, UUID id){
        FoodEntry entry = foodEntryRepository.findByIdAndUserId(id, userId).orElseThrow(FoodEntryNotFoundException::new);
        foodEntryRepository.delete(entry);
    }


    private  static void applyFields(FoodEntry e, FoodEntryRequest r) {
        e.setEatenAt(r.eatenAt());
        e.setMealType(r.mealType());
        e.setName(r.name().trim());
        e.setServingDesc(r.servingDesc());
        e.setServings(r.servings() != null ? r.servings() : BigDecimal.ONE);
        e.setCalories(r.calories());
        e.setProteinG(r.proteinG());
        e.setCarbsG(r.carbsG());
        e.setFatG(r.fatG());
    }







}
