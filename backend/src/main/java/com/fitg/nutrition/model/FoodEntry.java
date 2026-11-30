package com.fitg.nutrition.model;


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
@Table(name="food_entries")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FoodEntry extends BaseEntity {

    @Column(nullable = false) private UUID userId;
    @Column(nullable = false) private Instant eatenAt;

    @Enumerated(EnumType.STRING) @Column(nullable = false) private MealType mealType;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private FoodSource source = FoodSource.MANUAL;

    private String externalFoodId;
    @Column(nullable = false) private String name;
    private String servingDesc;
    @Column(nullable = false) private BigDecimal servings = BigDecimal.ONE;
    @Column(nullable = false) private int calories;
    @Column(name="protein_g")
    private BigDecimal proteinG;
    @Column(name="carbs_g")
    private BigDecimal carbsG;
    @Column(name="fat_g")
    private BigDecimal fatG;

    public FoodEntry(UUID userId, Instant eatenAt, MealType mealType, String name, int calories) {

        this.userId = userId;
        this.eatenAt = eatenAt;
        this.mealType = mealType;
        this.name = name;
        this.calories = calories;
    }


}
