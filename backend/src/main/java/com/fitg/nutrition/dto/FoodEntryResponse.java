package com.fitg.nutrition.dto;

import com.fitg.nutrition.model.FoodEntry;
import com.fitg.nutrition.model.FoodSource;
import com.fitg.nutrition.model.MealType;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.UUID;

public record FoodEntryResponse(
        UUID id, Instant eatenAt, MealType mealType, FoodSource source,
        String name, String servingDesc, BigDecimal servings, int calories,
        BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG
) {
    public static FoodEntryResponse from(FoodEntry e) {
           return new FoodEntryResponse(
                   e.getId(), e.getEatenAt(), e.getMealType(), e.getSource(), e.getName(), e.getServingDesc(),
                   e.getServings() ,e.getCalories(), e.getProteinG(), e.getCarbsG(), e.getFatG());
    }
}
