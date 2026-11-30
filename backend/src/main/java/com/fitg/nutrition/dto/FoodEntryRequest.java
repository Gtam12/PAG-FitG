package com.fitg.nutrition.dto;

import com.fitg.nutrition.model.MealType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record FoodEntryRequest(
        @NotNull Instant eatenAt,
        @NotNull MealType mealType,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 100) String servingDesc,
        @Positive @Digits(integer = 4, fraction = 2) BigDecimal servings,     // optional → service defaults to 1
        @NotNull @PositiveOrZero @Max(20000) Integer calories,
        @PositiveOrZero @Digits(integer = 5, fraction = 1) BigDecimal proteinG,
        @PositiveOrZero @Digits(integer = 5, fraction = 1) BigDecimal carbsG,
        @PositiveOrZero @Digits(integer = 5, fraction = 1) BigDecimal fatG
) {
}
